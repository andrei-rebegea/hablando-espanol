package dev.hablandoespanol.review;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.drills.DrillAttempt;
import dev.hablandoespanol.drills.DrillItem;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileDraft;
import dev.hablandoespanol.profile.ProfileService;
import dev.hablandoespanol.progress.LearningProgress;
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

import java.time.LocalDate;
import java.util.Collections;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

/** The daily review, from answers recorded earlier to the overview, against PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ReviewPageTest {

    private static final Locale RO = Locale.of("ro");

    @Autowired
    MockMvc mvc;

    @Autowired
    ProfileService profiles;

    @Autowired
    LearningProgress progress;

    @Autowired
    Reviews reviews;

    @Autowired
    MessageSource messages;

    @Autowired
    JdbcTemplate jdbc;

    private final ConjugationEngine engine = new ConjugationEngine();
    private final MockHttpSession session = new MockHttpSession();
    private Profile andrei;

    @BeforeEach
    void setUp() throws Exception {
        jdbc.update("DELETE FROM profile");
        andrei = profiles.create(draft("Andrei", true));
        mvc.perform(post("/choose/{id}", andrei.id()).session(session));
    }

    private static ProfileDraft draft(String name, boolean castilian) {
        return new ProfileDraft(name, CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31), castilian);
    }

    private String msg(String key, Object... args) {
        return messages.getMessage(key, args, RO);
    }

    private String page(String url) throws Exception {
        return mvc.perform(get(url).session(session)).andReturn().getResponse().getContentAsString();
    }

    private String answer(String url, String text) throws Exception {
        return mvc.perform(post(url).session(session).header("HX-Request", "true").param("answer", text))
                .andReturn().getResponse().getContentAsString();
    }

    private DrillAttempt attempt(boolean review) {
        return Collections.list(session.getAttributeNames()).stream().map(session::getAttribute)
                .filter(DrillAttempt.class::isInstance).map(DrillAttempt.class::cast)
                .filter(a -> a.drill().isReview() == review).findFirst().orElseThrow();
    }

    /** A whole drill answered wrongly, moved to yesterday. */
    private void yesterdaysLesson() throws Exception {
        page("/lessons/a2-01/drill");
        for (int i = 0; i < 15; i++) {
            answer("/lessons/a2-01/drill/answer", "xyz");
        }
        jdbc.update("UPDATE drill_answer SET answered_at = answered_at - INTERVAL '1 day'");
    }

    @Test
    void noAnswersYet() throws Exception {
        assertThat(page("/lessons")).doesNotContain(msg("review.start"));
        assertThat(page("/review/overview")).contains(msg("review.empty"));
        mvc.perform(get("/review").session(session)).andExpect(redirectedUrl("/review/overview"));
    }

    @Test
    void reviewingYesterdaysMistakes() throws Exception {
        yesterdaysLesson();
        assertThat(reviews.overview(andrei).due()).isEqualTo(15);
        assertThat(page("/lessons")).contains(msg("review.due", 15)).contains("href=\"/review\"");

        assertThat(page("/review")).contains("hx-post=\"/review/answer\"").doesNotContain("card peek");
        assertThat(answer("/review/answer", "xyz")).contains(msg("review.rule")).contains("href=\"/lessons/a2-01\"");

        String last = "";
        while (!attempt(true).finished()) {
            DrillItem item = attempt(true).current();
            last = answer("/review/answer", engine.form(item.verb(), item.tense(), item.person()).text());
        }
        assertThat(last).contains(msg("review.summary.title")).contains("href=\"/review/overview\"")
                .doesNotContain(msg("drill.summary.again"));

        assertThat(progress.answers(andrei.id())).hasSize(30).allMatch(a -> a.lessonId().equals("a2-01"));
        assertThat(progress.sessions(andrei.id())).as("only the lesson itself").hasSize(1);

        ReviewOverview after = reviews.overview(andrei);
        assertThat(after.due()).as("nothing twice on one day").isZero();
        assertThat(after.troubles()).as("only the one missed again").singleElement()
                .satisfies(t -> assertThat(t.missed()).isEqualTo(2));
        assertThat(page("/review/overview")).contains(msg("review.nothing"))
                .contains(msg("review.troubles.missedOf", 2, 2)).contains(after.troubles().getFirst().verb());
    }

    @Test
    void reviewKeepsTheLessonInProgress() throws Exception {
        yesterdaysLesson();
        page("/lessons/a2-02/drill");
        answer("/lessons/a2-02/drill/answer", "xyz");
        page("/review");
        answer("/review/answer", "xyz");
        assertThat(attempt(false).lessonId()).isEqualTo("a2-02");
        assertThat(attempt(false).answered()).hasSize(1);
        assertThat(attempt(true).answered()).hasSize(1);
    }

    @Test
    void otherProfileAndCastilianOption() throws Exception {
        yesterdaysLesson();
        assertThat(reviews.overview(profiles.create(draft("Maria", true))).started()).isFalse();

        int all = reviews.overview(andrei).due();
        profiles.update(andrei.id(), draft("Andrei", false));
        assertThat(reviews.overview(profiles.find(andrei.id()).orElseThrow()).due()).isLessThan(all);
    }
}
