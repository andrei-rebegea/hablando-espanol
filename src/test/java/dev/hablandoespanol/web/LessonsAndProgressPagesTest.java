package dev.hablandoespanol.web;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.curriculum.Curriculum;
import dev.hablandoespanol.curriculum.Lesson;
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
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The lessons page and the statistics page, with progress data in the database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LessonsAndProgressPagesTest {

    private static final Locale RO = Locale.of("ro");

    @Autowired
    MockMvc mvc;

    @Autowired
    ProfileService profiles;

    @Autowired
    Curriculum curriculum;

    @Autowired
    MessageSource messages;

    @Autowired
    JdbcTemplate jdbc;

    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM profile");
    }

    private Profile choose(CefrLevel current) throws Exception {
        Profile p = profiles.create(new ProfileDraft("Andrei", current, CefrLevel.B2, LocalDate.now().plusDays(350),
                true));
        mvc.perform(post("/choose/{id}", p.id()).session(session));
        return p;
    }

    private void finish(Profile p, List<Lesson> lessons) {
        Timestamp now = Timestamp.from(Instant.now());
        for (Lesson l : lessons) {
            jdbc.update("INSERT INTO lesson_session (profile_id, lesson_id, started_at, finished_at, correct,"
                    + " accent_only, other_form, wrong) VALUES (?, ?, ?, ?, 15, 0, 0, 0)", p.id(), l.id(), now, now);
        }
    }

    private String msg(String key, Object... args) {
        return messages.getMessage(key, args, RO);
    }

    @Test
    void lessonsPageSuggestsTheNextLesson() throws Exception {
        Profile p = choose(CefrLevel.A2);
        List<Lesson> a2 = curriculum.lessons(CefrLevel.A2);
        mvc.perform(get("/lessons").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"button\" href=\"/lessons/" + a2.get(0).id() + "\"")));
        finish(p, a2.subList(0, 2));
        String page = mvc.perform(get("/lessons").session(session)).andReturn().getResponse().getContentAsString();
        assertThat(page).contains("class=\"button\" href=\"/lessons/" + a2.get(2).id() + "\"")
                .contains(msg("lessons.today", 2))
                .contains("✓ " + msg("lessons.finished"));
        // Every lesson is listed and can be opened, including finished ones.
        curriculum.lessons().forEach(l -> assertThat(page).contains("/lessons/" + l.id() + "\""));
    }

    @Test
    void openingALesson() throws Exception {
        choose(CefrLevel.A2);
        String page = mvc.perform(get("/lessons/a2-01").session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("Tema: La bucătărie", msg("lesson.rules"), msg("lesson.examples"), "habl<strong>áis</strong>",
                "<strong>Trabajo</strong> en una oficina.", "Lucrez într-un birou.",
                "class=\"button\" href=\"/lessons/a2-01/drill\"");
        mvc.perform(get("/lessons/zz-99").session(session)).andExpect(status().isNotFound());
    }

    @Test
    void lessonWithTheCastilianOptionOff() throws Exception {
        Profile p = profiles.create(new ProfileDraft("Ana", CefrLevel.A2, CefrLevel.B2,
                LocalDate.now().plusDays(350), false));
        mvc.perform(post("/choose/{id}", p.id()).session(session));
        mvc.perform(get("/lessons/a2-01").session(session)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("vosotros"))))
                .andExpect(content().string(not(containsString("áis"))));
    }

    @Test
    void allA2LessonsFinished() throws Exception {
        Profile p = choose(CefrLevel.A2);
        finish(p, curriculum.lessons(CefrLevel.A2));
        String suggestion = msg("level.completed", "A2", "B1");
        mvc.perform(get("/progress").session(session)).andExpect(content().string(containsString(suggestion)));
        mvc.perform(get("/lessons").session(session))
                .andExpect(content().string(containsString(suggestion)))
                .andExpect(content().string(containsString(curriculum.lessons(CefrLevel.B1).getFirst().title())));
        assertThat(profiles.find(p.id()).orElseThrow().currentLevel()).isEqualTo(CefrLevel.A2);
    }

    @Test
    void levelWithoutContent() throws Exception {
        choose(CefrLevel.B1);
        jdbc.update("UPDATE profile SET current_level = 'B2', target_level = 'C1'");
        mvc.perform(get("/lessons").session(session))
                .andExpect(content().string(containsString(msg("lessons.notAvailable", "B2"))))
                .andExpect(content().string(not(containsString(msg("lessons.next")))));
    }

    @Test
    void a1LearnerIsToldA1LessonsAreMissing() throws Exception {
        choose(CefrLevel.A1);
        mvc.perform(get("/lessons").session(session))
                .andExpect(content().string(containsString(msg("lessons.belowContent", "A1"))))
                .andExpect(content().string(containsString(curriculum.lessons(CefrLevel.A2).getFirst().title())));
    }

    @Test
    void statisticsPageForANewLearner() throws Exception {
        choose(CefrLevel.A2);
        mvc.perform(get("/progress").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(msg("progress.status.NO_RECENT_PACE"))))
                .andExpect(content().string(containsString(msg("progress.today", 0))))
                .andExpect(content().string(containsString("Ritm necesar: 2,3 lecții pe zi")))
                .andExpect(content().string(containsString(msg("progress.estimate", 400, "A2", "B2", 800))))
                .andExpect(content().string(containsString(msg("progress.group.warning", "citit și scris"))))
                .andExpect(content().string(containsString(msg("progress.group.warning", "ascultat și vorbit"))));
    }

    @Test
    void statisticsPageAfterSomeLessons() throws Exception {
        Profile p = choose(CefrLevel.A2);
        finish(p, curriculum.lessons(CefrLevel.A2).subList(0, 3));
        mvc.perform(get("/progress").session(session))
                .andExpect(content().string(containsString(msg("progress.today", 3))))
                .andExpect(content().string(containsString(msg("progress.status.BEHIND"))))
                .andExpect(content().string(containsString(msg("progress.recentPace", "0,2"))))
                .andExpect(content().string(containsString(msg("progress.group", 1, "citit + scris", 3))))
                .andExpect(content().string(containsString(msg("progress.group", 2, "ascultat + vorbit", 0))))
                .andExpect(content().string(not(containsString(msg("progress.group.warning", "citit și scris")))));
    }
}
