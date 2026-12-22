package dev.hablandoespanol.web;

import dev.hablandoespanol.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Locale;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LayoutTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    MessageSource messages;

    @Test
    void pageTitleComesFromTheLocalizationFile() throws Exception {
        String appName = messages.getMessage("app.name", null, Locale.of("ro"));
        mvc.perform(get("/profiles/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>" + messages.getMessage("profile.create.title", null,
                        Locale.of("ro")) + " · " + appName + "</title>")))
                .andExpect(content().string(matchesPattern("(?s).*/webjars/htmx.org/[0-9.]*/?dist/htmx.min.js.*")))
                .andExpect(content().string(containsString("Spaniolă din Spania")));
    }

    @Test
    void htmxIsServedFromTheWebJar() throws Exception {
        mvc.perform(get("/webjars/htmx.org/dist/htmx.min.js")).andExpect(status().isOk());
    }
}
