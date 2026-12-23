package dev.hablandoespanol.writing;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileDraft;
import dev.hablandoespanol.profile.ProfileService;
import dev.hablandoespanol.writing.internal.CorrectionUnavailableException;
import dev.hablandoespanol.writing.internal.ModelAnswer;
import dev.hablandoespanol.writing.internal.SentenceCorrector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Writing, saving, reporting and the overview, against PostgreSQL and with a stand-in for the model. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, WritingPagesTest.FakeModel.class})
class WritingPagesTest {

    private static final Locale RO = Locale.of("ro");
    private static final String URL = "/lessons/a2-01/writing";

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeModel {
        final Map<String, ModelAnswer> answers = new HashMap<>();
        boolean running = true;
        int asked;

        @Bean
        @Primary
        SentenceCorrector fakeCorrector() {
            return new SentenceCorrector() {
                @Override
                public ModelAnswer correct(String sentence) {
                    asked++;
                    if (!running) {
                        throw new CorrectionUnavailableException("stopped", null);
                    }
                    return answers.getOrDefault(sentence, new ModelAnswer(sentence, List.of(), "Corect.", "{}", 1, 1));
                }

                @Override
                public void prepare() {
                }
            };
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ProfileService profiles;

    @Autowired
    WritingService writing;

    @Autowired
    MessageSource messages;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    Curriculum curriculum;

    @Autowired
    FakeModel model;

    private final MockHttpSession session = new MockHttpSession();
    private Profile andrei;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("DELETE FROM profile");
        model.answers.clear();
        model.running = true;
        model.asked = 0;
        answer("Mi casa es en el centro.", "Mi casa está en el centro.", "Locația se exprimă cu estar.",
                new ModelAnswer.Change("es", "está", "estar", "PRESENT_INDICATIVE", "EL", "SER_ESTAR"));
        answer("Gracias para todo.", "Gracias por todo.", "Mulțumim cu por.",
                new ModelAnswer.Change("para", "por", "", "NONE", "NONE", "PREPOSITION"));
        answer("Pienso a mi madre.", "Pienso en mi madre.", "Pensar en.",
                new ModelAnswer.Change("a", "en", "pensar", "NONE", "NONE", "PREPOSITION"));
        answer("Ellos dormían ayer.", "Ellos dormieron ayer.", "Trecut.",
                new ModelAnswer.Change("dormían", "dormieron", "dormir", "PRETERITE", "ELLOS", "TENSE"));
        andrei = profile("Andrei");
        mvc.perform(post("/choose/{id}", andrei.id()).session(session));
    }

    private void answer(String original, String corrected, String explanation, ModelAnswer.Change... changes) {
        model.answers.put(original, new ModelAnswer(corrected, List.of(changes), explanation, "{raw}", 1.5, 10));
    }

    private Profile profile(String name) {
        return profiles.create(new ProfileDraft(name, CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31), true));
    }

    private String msg(String key, Object... args) {
        return messages.getMessage(key, args, RO);
    }

    private String page(String url) throws Exception {
        return mvc.perform(get(url).session(session)).andReturn().getResponse().getContentAsString();
    }

    private String write(String text) throws Exception {
        return send(URL, "text", text);
    }

    private String send(String url, String name, String value) throws Exception {
        return mvc.perform(post(url).session(session).header("HX-Request", "true").param(name, value))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private WritingSentence only() {
        List<WritingSentence> all = writing.overview(andrei.id(), null).sentences();
        assertThat(all).hasSize(1);
        return all.getFirst();
    }

    @Test
    void taskOfTheLesson() throws Exception {
        assertThat(page("/lessons/a2-01")).contains("href=\"" + URL + "\"");
        assertThat(page(URL)).contains(msg("writing.position", 1, 3)).contains("La bucătărie").contains("presente")
                .contains(msg("writing.disclaimer"));
        mvc.perform(get("/lessons/nope/writing").session(session)).andExpect(status().isNotFound());
    }

    @Test
    void offeredAfterTheDrill() throws Exception {
        page("/lessons/a2-01/drill");
        String last = "";
        for (int i = 0; i < 15; i++) {
            last = send("/lessons/a2-01/drill/answer", "answer", "xyz");
        }
        assertThat(last).contains("href=\"" + URL + "\"").contains(msg("writing.offer"));
    }

    @Test
    void correctedSentence() throws Exception {
        String html = write("  Mi casa es   en el centro. ");
        assertThat(html).contains("<del>es</del>").contains("<ins>está</ins>")
                .contains("Locația se exprimă cu estar.").contains("estar, presente, él/ella/usted")
                .contains(msg("writing.formChecked")).contains(msg("writing.position", 2, 3))
                .doesNotContain("<html");
        WritingSentence s = only();
        assertThat(s.original()).isEqualTo("Mi casa es en el centro.");
        assertThat(s.model()).isEqualTo("gemma4:26b");
        assertThat(s.instructions()).isNotBlank();
        assertThat(s.rawAnswer()).isEqualTo("{raw}");
        assertThat(s.mistakes()).singleElement().satisfies(m -> assertThat(m.category())
                .isEqualTo(MistakeCategory.SER_ESTAR));
    }

    @Test
    void nothingToCorrectAndHint() throws Exception {
        assertThat(write("Los niños dormieron mucho.")).contains(msg("writing.hint", "dormieron → durmieron"))
                .doesNotContain(msg("writing.noMistake"));
        assertThat(only().state()).isEqualTo(SentenceState.NO_MISTAKE_FOUND);
        assertThat(write("Los niños duermen mucho.")).contains(msg("writing.noMistake"));
    }

    @Test
    void prepositionIsNotVerified() throws Exception {
        assertThat(write("Gracias para todo.")).contains("<ins>por</ins>").doesNotContain(msg("writing.formChecked"));
    }

    @Test
    void uncertainCorrection() throws Exception {
        assertThat(write("Ellos dormían ayer.")).contains(msg("writing.uncertain"))
                .contains(msg("writing.formUnknown.suggestion", "dormieron", "dormir", "durmieron"));
        assertThat(writing.overview(andrei.id(), null).counts()).isEmpty();
        assertThat(page("/writing/mistakes")).contains(msg("writing.uncertain")).contains(msg("mistakes.none"));
    }

    @Test
    void emptyOrTooLong() throws Exception {
        assertThat(write("   ")).contains(msg("writing.error.empty"));
        String text = "a".repeat(250);
        assertThat(write(text)).contains(msg("writing.error.tooLong", 200, 250)).contains(text);
        assertThat(model.asked).isZero();
        write("b".repeat(200));
        assertThat(only().original()).hasSize(200);
    }

    @Test
    void textIsEscaped() throws Exception {
        assertThat(write("<script>x</script>")).doesNotContain("<script>").contains("&lt;script&gt;");
    }

    @Test
    void withoutJavaScript() throws Exception {
        mvc.perform(post(URL).session(session).param("text", "Hoy cocino.")).andExpect(redirectedUrl(URL));
        assertThat(page(URL)).contains("Hoy cocino.");
        assertThat(mvc.perform(post(URL).session(session).param("text", "")).andReturn().getResponse()
                .getContentAsString()).contains("<html").contains(msg("writing.error.empty"));
    }

    @Test
    void modelStoppedAndRetry() throws Exception {
        model.running = false;
        assertThat(write("Mi casa es en el centro.")).contains(msg("writing.waiting")).contains(msg("writing.retry"));
        WritingSentence saved = only();
        assertThat(saved.isWaiting()).isTrue();
        String retry = "/writing/" + saved.id() + "/retry";
        assertThat(send(retry, "x", "")).contains(msg("writing.waiting"));

        model.running = true;
        assertThat(send(retry, "x", "")).contains("<ins>está</ins>");
        assertThat(only().writtenAt()).isEqualTo(saved.writtenAt());
        int asked = model.asked;
        send(retry, "x", "");
        assertThat(model.asked).as("already corrected").isEqualTo(asked);
    }

    @Test
    void reportAndWithdraw() throws Exception {
        write("Gracias para todo.");
        String report = "/writing/" + only().id() + "/report";
        assertThat(send(report, "reported", "true")).contains(msg("writing.reported"));
        assertThat(writing.overview(andrei.id(), null).counts()).isEmpty();
        assertThat(only().mistakes()).as("kept").hasSize(1);
        assertThat(send(report, "reported", "false")).doesNotContain(msg("writing.reported"));
        assertThat(writing.overview(andrei.id(), null).counts()).containsEntry(MistakeCategory.PREPOSITION, 1);
    }

    @Test
    void overviewByCategory() throws Exception {
        assertThat(page("/writing/mistakes")).contains(msg("mistakes.empty"));
        write("Mi casa es en el centro.");
        write("Gracias para todo.");
        write("Pienso a mi madre.");
        assertThat(writing.overview(andrei.id(), null).counts().toString())
                .isEqualTo("{PREPOSITION=2, SER_ESTAR=1}");
        String html = page("/writing/mistakes?category=SER_ESTAR");
        assertThat(html).contains("Mi casa ").doesNotContain("Mulțumim cu por.");
        assertThat(page("/writing/mistakes")).contains("Mulțumim cu por.").contains("Pensar en.")
                .contains(curriculum.lesson("a2-01").orElseThrow().title());
        mvc.perform(get("/writing/mistakes?category=NOPE").session(session)).andExpect(status().isBadRequest());
    }

    @Test
    void profilesAreSeparateAndDeletedWithTheirSentences() throws Exception {
        write("Gracias para todo.");
        long id = only().id();
        Profile maria = profile("Maria");
        MockHttpSession other = new MockHttpSession();
        mvc.perform(post("/choose/{id}", maria.id()).session(other));
        assertThat(mvc.perform(get("/writing/mistakes").session(other)).andReturn().getResponse()
                .getContentAsString()).contains(msg("mistakes.empty"));
        mvc.perform(post("/writing/{id}/report", id).session(other).param("reported", "true"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/writing/{id}/retry", id).session(other)).andExpect(status().isNotFound());

        profiles.delete(andrei.id());
        assertThat(jdbc.queryForObject("SELECT (SELECT count(*) FROM writing_sentence)"
                + " + (SELECT count(*) FROM writing_mistake)", Integer.class)).isZero();
    }
}
