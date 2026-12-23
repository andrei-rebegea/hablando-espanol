package dev.hablandoespanol.drills.internal;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.drills.AnswerChecked;
import dev.hablandoespanol.drills.DrillAttempt;
import dev.hablandoespanol.drills.DrillFinished;
import dev.hablandoespanol.drills.DrillItem;
import dev.hablandoespanol.drills.Outcome;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileDraft;
import dev.hablandoespanol.profile.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The drill page: htmx answers, in-place feedback, the final summary and the published events. */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@Import(TestcontainersConfiguration.class)
class DrillPageTest {

    private static final Locale RO = Locale.of("ro");

    @Autowired
    MockMvc mvc;

    @Autowired
    ProfileService profiles;

    @Autowired
    MessageSource messages;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ApplicationEvents events;

    private final ConjugationEngine engine = new ConjugationEngine();
    private final MockHttpSession session = new MockHttpSession();
    private Profile andrei;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("DELETE FROM profile");
        andrei = profiles.create(new ProfileDraft("Andrei", CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31),
                true));
        mvc.perform(post("/choose/{id}", andrei.id()).session(session));
    }

    private DrillAttempt attempt() {
        return Collections.list(session.getAttributeNames()).stream().map(session::getAttribute)
                .filter(DrillAttempt.class::isInstance).map(DrillAttempt.class::cast).findFirst().orElseThrow();
    }

    private String expected(DrillItem item) {
        return engine.form(item.verb(), item.tense(), item.person()).text();
    }

    private String msg(String key, Object... args) {
        return messages.getMessage(key, args, RO);
    }

    @Test
    void drillPageShowsTheFirstItem() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Indefinido: ser, ir, estar, tener")))
                .andExpect(content().string(containsString("hx-post=\"/lessons/a2-15/drill/answer\"")))
                .andExpect(content().string(containsString(msg("drill.position", 1, 15, "pretérito indefinido"))));
        assertThat(attempt().drill().items()).hasSize(15);
    }

    @Test
    void lookingUpTheRule() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session))
                .andExpect(content().string(containsString("<details class=\"card peek\">")))
                .andExpect(content().string(containsString(msg("lesson.peek"))))
                .andExpect(content().string(containsString("est<strong>uve</strong>")));
    }

    @Test
    void htmxAnswerReturnsTheFeedbackFragment() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        DrillItem first = attempt().current();
        mvc.perform(get("/lessons/a2-15/drill").session(session))
                .andExpect(content().string(containsString("Tema: Vacanța trecută")))
                .andExpect(content().string(not(containsString(first.romanian()))));
        mvc.perform(post("/lessons/a2-15/drill/answer").session(session).header("HX-Request", "true")
                        .param("answer", expected(first)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<div id=\"drill\">")))
                .andExpect(content().string(not(containsString("<html"))))
                .andExpect(content().string(containsString(msg("drill.feedback.correct"))))
                .andExpect(content().string(containsString(first.romanian())))
                .andExpect(content().string(containsString("<progress value=\"1\" max=\"15\"")))
                .andExpect(content().string(containsString(msg("drill.position", 2, 15, "pretérito indefinido"))));
    }

    @Test
    void answerWithoutHtmxRedirectsToTheDrill() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        mvc.perform(post("/lessons/a2-15/drill/answer").session(session).param("answer", "xyz"))
                .andExpect(redirectedUrl("/lessons/a2-15/drill"));
        mvc.perform(get("/lessons/a2-15/drill").session(session))
                .andExpect(content().string(containsString(msg("drill.feedback.wrong", expected(attempt().answered().getFirst().item())))));
    }

    @Test
    void drillSummary() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        String last = "";
        for (int i = 0; i < 15; i++) {
            DrillItem item = attempt().current();
            String answer = i < 10 ? expected(item) : "xyz";
            last = mvc.perform(post("/lessons/a2-15/drill/answer").session(session).header("HX-Request", "true")
                    .param("answer", answer)).andReturn().getResponse().getContentAsString();
        }
        assertThat(last).contains(msg("drill.summary.title"), msg("drill.summary.correct", 10),
                msg("drill.summary.wrong", 5), msg("drill.summary.accentOnly", 0), msg("drill.summary.otherForm", 0));

        assertThat(events.stream(AnswerChecked.class)).hasSize(15)
                .allSatisfy(e -> assertThat(e.profileId()).isEqualTo(andrei.id()));
        assertThat(events.stream(DrillFinished.class)).singleElement().satisfies(e -> {
            assertThat(e.profileId()).isEqualTo(andrei.id());
            assertThat(e.lessonId()).isEqualTo("a2-15");
            assertThat(e.correct()).isEqualTo(10);
            assertThat(e.wrong()).isEqualTo(5);
            assertThat(e.total()).isEqualTo(15);
        });
    }

    @Test
    void repeatingStartsANewAttempt() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        DrillAttempt first = attempt();
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        assertThat(attempt()).isSameAs(first);
        mvc.perform(get("/lessons/a2-15/drill").param("again", "true").session(session));
        assertThat(attempt()).isNotSameAs(first);
    }

    @Test
    void castilianOptionOffLeavesOutVosotros() throws Exception {
        profiles.update(andrei.id(), new ProfileDraft("Andrei", CefrLevel.A2, CefrLevel.B2,
                LocalDate.of(2027, 12, 31), false));
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        assertThat(attempt().drill().items()).extracting(DrillItem::person).doesNotContain(Person.VOSOTROS);
    }

    @Test
    void unknownLessonIsNotFound() throws Exception {
        mvc.perform(get("/lessons/zz-99/drill").session(session)).andExpect(status().isNotFound());
    }

    @Test
    void outcomeClassesAreRendered() throws Exception {
        mvc.perform(get("/lessons/a2-15/drill").session(session));
        mvc.perform(post("/lessons/a2-15/drill/answer").session(session).header("HX-Request", "true")
                        .param("answer", "xyz"))
                .andExpect(content().string(containsString("answer " + Outcome.WRONG.name().toLowerCase())));
    }
}
