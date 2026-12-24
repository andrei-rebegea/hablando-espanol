package dev.hablandoespanol.questions;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileDraft;
import dev.hablandoespanol.profile.ProfileService;
import dev.hablandoespanol.questions.internal.AnswerUnavailableException;
import dev.hablandoespanol.questions.internal.ModelReply;
import dev.hablandoespanol.questions.internal.QuestionAnswerer;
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

/** Asking, sources, checks, saving and reporting, against PostgreSQL and with a stand-in for the model. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, QuestionPagesTest.FakeModel.class})
class QuestionPagesTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeModel {
        final Map<String, ModelReply> replies = new HashMap<>();
        boolean running = true;
        int asked;
        int prepared;

        @Bean
        @Primary
        QuestionAnswerer fakeAnswerer() {
            return new QuestionAnswerer() {
                @Override
                public ModelReply answer(String question) {
                    asked++;
                    if (!running) {
                        throw new AnswerUnavailableException("stopped", null);
                    }
                    return replies.getOrDefault(question, reply("answered", "Răspuns.", List.of("a2-04")));
                }

                @Override
                public void prepare() {
                    prepared++;
                }
            };
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ProfileService profiles;

    @Autowired
    QuestionService questions;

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

    static ModelReply reply(String coverage, String answer, List<String> lessons, String... calls) {
        return new ModelReply(coverage, answer, lessons, List.of(calls), "{raw}", 1, 1);
    }

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("DELETE FROM profile");
        model.replies.clear();
        model.running = true;
        model.asked = 0;
        model.prepared = 0;
        andrei = profile("Andrei");
        mvc.perform(post("/choose/{id}", andrei.id()).session(session));
    }

    private Profile profile(String name) {
        return profiles.create(new ProfileDraft(name, CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31), true));
    }

    private String msg(String key, Object... args) {
        return messages.getMessage(key, args, Locale.of("ro"));
    }

    private String page(String url) throws Exception {
        return mvc.perform(get(url).session(session)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
    }

    private String send(String url, String name, String value) throws Exception {
        return mvc.perform(post(url).session(session).header("HX-Request", "true").param(name, value))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    private String ask(String text) throws Exception {
        return send("/questions", "text", text);
    }

    private GrammarQuestion only() {
        assertThat(questions.of(andrei.id())).hasSize(1);
        return questions.of(andrei.id()).getFirst();
    }

    @Test
    void openingThePageLoadsTheModel() throws Exception {
        assertThat(page("/questions")).contains(msg("questions.disclaimer")).contains(msg("questions.empty"));
        assertThat(model.prepared).isEqualTo(1);
        assertThat(page("/lessons/a2-04")).contains(msg("questions.offer")).contains(msg("nav.questions"));
    }

    @Test
    void answerWithSources() throws Exception {
        model.replies.put("De ce podemos?", reply("answered", "Accentul cade pe *podemos*.",
                List.of("a2-04", "a2-99", "a2-04")));
        String html = ask("  De ce   podemos? ");
        assertThat(html).contains("<em lang=\"es\">podemos</em>").contains("href=\"/lessons/a2-04\"")
                .contains(curriculum.lesson("a2-04").orElseThrow().title().replace(">", "&gt;")).doesNotContain("a2-99")
                .contains("poder, presente, nosotros").doesNotContain(msg("questions.noSource")).doesNotContain("<html");
        GrammarQuestion q = only();
        assertThat(q.question()).isEqualTo("De ce podemos?");
        assertThat(q.lessonIds()).containsExactly("a2-04");
        assertThat(q.model()).isEqualTo("gemma4:26b");
        assertThat(q.instructions()).isEqualTo("2");
        assertThat(q.rawAnswer()).isEqualTo("{raw}");
    }

    @Test
    void formOfAnotherPersonAndFormThatDoesNotExist() throws Exception {
        model.replies.put("ajunsesem?", reply("answered", "Se spune *habíamos llegado*, nu *dormieron*.", List.of("a2-99")));
        assertThat(ask("ajunsesem?")).contains("llegar, pretérito pluscuamperfecto, nosotros")
                .contains(msg("questions.warning", "dormieron → durmieron")).contains(msg("questions.noSource"));
    }

    @Test
    void tablesFromTheEngine() throws Exception {
        model.replies.put("tener?", reply("answered", "Formele sunt mai jos.", List.of(), "tener all"));
        assertThat(ask("tener?")).contains("tuvisteis").contains("habríais tenido")
                .contains(msg("questions.source.engine")).doesNotContain(msg("questions.noSource"));
    }

    @Test
    void notInTheLessons() throws Exception {
        model.replies.put("Por sau para?", reply("not_in_lessons", "Lecțiile nu explică.", List.of("a2-04")));
        model.replies.put("Parțial?", reply("partly", "O parte.", List.of("a2-04")));
        assertThat(ask("Por sau para?")).contains(msg("questions.notInLessons")).doesNotContain("/lessons/a2-04")
                .doesNotContain(msg("questions.noSource"));
        assertThat(ask("Parțial?")).contains(msg("questions.partly"));
        assertThat(page("/questions?missing=true")).contains("Por sau para?").doesNotContain("Parțial?");
        assertThat(page("/questions")).contains("Por sau para?").contains("Parțial?");
    }

    @Test
    void emptyOrTooLong() throws Exception {
        assertThat(ask("   ")).contains(msg("questions.error.empty"));
        String text = "a".repeat(400);
        assertThat(ask(text)).contains(msg("questions.error.tooLong", 300, 400)).contains(text);
        assertThat(model.asked).isZero();
        ask("b".repeat(300));
        assertThat(only().question()).hasSize(300);
    }

    @Test
    void textIsEscaped() throws Exception {
        model.replies.put("<script>q</script>", reply("answered", "<script>a</script> *<b>x</b>*", List.of("a2-04")));
        assertThat(ask("<script>q</script>")).doesNotContain("<script>").doesNotContain("<b>x")
                .contains("&lt;script&gt;a");
    }

    @Test
    void withoutJavaScript() throws Exception {
        mvc.perform(post("/questions").session(session).param("text", "Ce e?")).andExpect(redirectedUrl("/questions"));
        assertThat(page("/questions")).contains("Ce e?").contains("Răspuns.");
        assertThat(mvc.perform(post("/questions").session(session).param("text", "")).andReturn().getResponse()
                .getContentAsString()).contains("<html").contains(msg("questions.error.empty"));
        mvc.perform(post("/questions/{id}/delete", only().id()).session(session)).andExpect(redirectedUrl("/questions"));
        assertThat(questions.of(andrei.id())).isEmpty();
    }

    @Test
    void modelStoppedAndRetry() throws Exception {
        model.running = false;
        assertThat(ask("Ce e?")).contains(msg("questions.waiting")).contains(msg("questions.retry"));
        String retry = "/questions/" + only().id() + "/retry";
        assertThat(send(retry, "x", "")).contains(msg("questions.waiting"));
        model.running = true;
        assertThat(send(retry, "x", "")).contains("Răspuns.");
        int asked = model.asked;
        send(retry, "x", "");
        assertThat(model.asked).as("already answered").isEqualTo(asked);
    }

    @Test
    void reportWithdrawAndDelete() throws Exception {
        ask("Ce e?");
        String url = "/questions/" + only().id();
        assertThat(send(url + "/report", "reported", "true")).contains(msg("questions.reported"));
        assertThat(only().reported()).isTrue();
        assertThat(send(url + "/report", "reported", "false")).doesNotContain(msg("questions.reported"));
        assertThat(send(url + "/delete", "x", "").strip()).isEmpty();
        assertThat(questions.of(andrei.id())).isEmpty();
    }

    @Test
    void profilesAreSeparate() throws Exception {
        ask("Ce e?");
        long id = only().id();
        Profile maria = profile("Maria");
        MockHttpSession other = new MockHttpSession();
        mvc.perform(post("/choose/{id}", maria.id()).session(other));
        assertThat(mvc.perform(get("/questions").session(other)).andReturn().getResponse().getContentAsString())
                .doesNotContain("Ce e?");
        for (String action : List.of("retry", "delete", "report")) {
            mvc.perform(post("/questions/{id}/" + action, id).session(other).param("reported", "true"))
                    .andExpect(status().isNotFound());
        }
        profiles.delete(andrei.id());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM grammar_question", Integer.class)).isZero();
    }
}
