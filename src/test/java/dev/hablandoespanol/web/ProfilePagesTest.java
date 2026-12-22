package dev.hablandoespanol.web;

import dev.hablandoespanol.TestcontainersConfiguration;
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

import java.time.LocalDate;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Scenarios of the learner-profiles spec through the web pages. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProfilePagesTest {

    private static final Locale RO = Locale.of("ro");

    @Autowired
    MockMvc mvc;

    @Autowired
    ProfileService profiles;

    @Autowired
    MessageSource messages;

    @Autowired
    JdbcTemplate jdbc;

    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM profile");
    }

    private Profile profile(String name) {
        return profiles.create(new ProfileDraft(name, CefrLevel.A2, CefrLevel.B2, LocalDate.of(2027, 12, 31), true));
    }

    private String msg(String key, Object... args) {
        return messages.getMessage(key, args, RO);
    }

    @Test
    void emptyInstallation() throws Exception {
        mvc.perform(get("/").session(session)).andExpect(redirectedUrl("/profiles/new"));
        mvc.perform(get("/lessons").session(session)).andExpect(redirectedUrl("/profiles/new"));
        mvc.perform(get("/profiles/new").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(msg("profile.create.submit"))));
    }

    @Test
    void noProfileChosen() throws Exception {
        profile("Andrei");
        mvc.perform(get("/lessons").session(session)).andExpect(redirectedUrl("/"));
        mvc.perform(get("/profile/edit").session(session)).andExpect(redirectedUrl("/"));
    }

    @Test
    void choosingAndSwitchingProfile() throws Exception {
        Profile andrei = profile("Andrei");
        Profile maria = profile("Maria");

        mvc.perform(post("/choose/{id}", andrei.id()).session(session)).andExpect(redirectedUrl("/lessons"));
        mvc.perform(get("/lessons").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(msg("lessons.greeting", "Andrei"))));

        mvc.perform(get("/").session(session)).andExpect(status().isOk());
        mvc.perform(post("/choose/{id}", maria.id()).session(session)).andExpect(redirectedUrl("/lessons"));
        mvc.perform(get("/lessons").session(session))
                .andExpect(content().string(containsString(msg("lessons.greeting", "Maria"))))
                .andExpect(content().string(not(containsString(msg("lessons.greeting", "Andrei")))));
    }

    @Test
    void chooserInRomanian() throws Exception {
        profile("Andrei");
        mvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<h1>" + msg("chooser.title") + "</h1>")))
                .andExpect(content().string(containsString(msg("chooser.new"))))
                .andExpect(content().string(containsString(">Andrei</button>")))
                .andExpect(content().string(containsString("Cine învață azi?")));
    }

    @Test
    void creatingAProfileMakesItCurrent() throws Exception {
        mvc.perform(post("/profiles/new").session(session)
                        .param("name", "Andrei").param("currentLevel", "A2").param("targetLevel", "B2")
                        .param("targetDate", "2027-12-31").param("castilian", "true").param("_castilian", "on"))
                .andExpect(redirectedUrl("/lessons"));
        assertThat(profiles.all()).singleElement().satisfies(p -> {
            assertThat(p.name()).isEqualTo("Andrei");
            assertThat(p.castilian()).isTrue();
        });
        mvc.perform(get("/lessons").session(session)).andExpect(status().isOk());
    }

    @Test
    void castilianOptionIsOnByDefaultInTheForm() throws Exception {
        mvc.perform(get("/profiles/new").session(session))
                .andExpect(content().string(containsString("name=\"castilian\" value=\"true\" checked=\"checked\"")));
    }

    @Test
    void invalidProfileShowsTheRomanianMessage() throws Exception {
        mvc.perform(post("/profiles/new").session(session)
                        .param("name", "Andrei").param("currentLevel", "B1").param("targetLevel", "B1")
                        .param("targetDate", "2027-12-31").param("_castilian", "on"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(msg("profile.targetLevel.notAbove"))));
        assertThat(profiles.anyExists()).isFalse();
        mvc.perform(post("/profiles/new").session(session)
                        .param("name", "Andrei").param("currentLevel", "A2").param("targetLevel", "B2")
                        .param("targetDate", "nu e o dată").param("_castilian", "on"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(msg("typeMismatch.form.targetDate"))));
    }

    @Test
    void editingTheCurrentProfile() throws Exception {
        Profile andrei = profile("Andrei");
        mvc.perform(post("/choose/{id}", andrei.id()).session(session));
        mvc.perform(get("/profile/edit").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Andrei\"")));
        mvc.perform(post("/profile/edit").session(session)
                        .param("name", "Andrei").param("currentLevel", "B1").param("targetLevel", "B2")
                        .param("targetDate", "2027-12-31").param("_castilian", "on"))
                .andExpect(redirectedUrl("/lessons"));
        Profile updated = profiles.find(andrei.id()).orElseThrow();
        assertThat(updated.currentLevel()).isEqualTo(CefrLevel.B1);
        assertThat(updated.castilian()).isFalse();
    }

    @Test
    void deletingTheCurrentProfileAfterConfirmation() throws Exception {
        Profile andrei = profile("Andrei");
        Profile maria = profile("Maria");
        mvc.perform(post("/choose/{id}", maria.id()).session(session));
        mvc.perform(get("/profile/delete").session(session))
                .andExpect(content().string(containsString(msg("profile.delete.title", "Maria"))));
        mvc.perform(post("/profile/delete").session(session)).andExpect(redirectedUrl("/"));
        assertThat(profiles.find(maria.id())).isEmpty();
        assertThat(profiles.find(andrei.id())).isPresent();
        mvc.perform(get("/lessons").session(session)).andExpect(redirectedUrl("/"));
    }

    @Test
    void choosingAProfileDeletedMeanwhile() throws Exception {
        Profile andrei = profile("Andrei");
        profile("Maria");
        profiles.delete(andrei.id());
        mvc.perform(post("/choose/{id}", andrei.id()).session(session)).andExpect(redirectedUrl("/"));
    }
}
