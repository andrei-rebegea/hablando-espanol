package dev.hablandoespanol;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.drills.DrillItem;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

/**
 * The whole path through the application against PostgreSQL: empty installation, create a profile, finish a
 * lesson's drill, and find the session on the lessons and statistics pages.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EndToEndTest {

    private static final Locale RO = Locale.of("ro");

    @Autowired
    MockMvc mvc;

    @Autowired
    MessageSource messages;

    @Autowired
    JdbcTemplate jdbc;

    private final MockHttpSession session = new MockHttpSession();
    private final ConjugationEngine engine = new ConjugationEngine();

    /** The current item of the drill attempt kept in the session (read through its public API). */
    private DrillItem currentItem() throws Exception {
        Object attempt = Collections.list(session.getAttributeNames()).stream().map(session::getAttribute)
                .filter(a -> a.getClass().getSimpleName().equals("DrillAttempt")).findFirst().orElseThrow();
        Method current = attempt.getClass().getMethod("current");
        return (DrillItem) current.invoke(attempt);
    }

    private String page(String url) throws Exception {
        return mvc.perform(get(url).session(session)).andReturn().getResponse().getContentAsString();
    }

    @Test
    void createProfileFinishALessonAndSeeItCounted() throws Exception {
        jdbc.update("DELETE FROM profile");
        mvc.perform(get("/").session(session)).andExpect(redirectedUrl("/profiles/new"));

        mvc.perform(post("/profiles/new").session(session)
                        .param("name", "Andrei").param("currentLevel", "A2").param("targetLevel", "B2")
                        .param("targetDate", LocalDate.now().plusYears(1).toString())
                        .param("castilian", "true").param("_castilian", "on"))
                .andExpect(redirectedUrl("/lessons"));

        String lessons = page("/lessons");
        assertThat(lessons).contains("class=\"button\" href=\"/lessons/a2-01\"");

        assertThat(page("/lessons/a2-01")).contains("class=\"button\" href=\"/lessons/a2-01/drill\"");
        page("/lessons/a2-01/drill");
        for (int i = 0; i < 15; i++) {
            DrillItem item = currentItem();
            String answer = i == 0 ? "xyz" : engine.form(item.verb(), item.tense(), item.person()).text();
            mvc.perform(post("/lessons/a2-01/drill/answer").session(session).header("HX-Request", "true")
                    .param("answer", answer));
        }

        assertThat(page("/lessons"))
                .contains(messages.getMessage("lessons.today", new Object[]{1}, RO))
                .contains("class=\"button\" href=\"/lessons/a2-02\"");
        assertThat(page("/progress"))
                .contains(messages.getMessage("progress.today", new Object[]{1}, RO))
                .contains(messages.getMessage("progress.total", new Object[]{1}, RO))
                .contains(messages.getMessage("progress.group", new Object[]{1, "citit + scris", 1}, RO));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM drill_answer", Integer.class)).isEqualTo(15);
        assertThat(jdbc.queryForObject("SELECT wrong FROM lesson_session", Integer.class)).isEqualTo(1);
    }
}
