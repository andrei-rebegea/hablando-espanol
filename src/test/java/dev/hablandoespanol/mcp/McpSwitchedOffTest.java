package dev.hablandoespanol.mcp;

import dev.hablandoespanol.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.ai.mcp.server.enabled=false")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class McpSwitchedOffTest {

    @Autowired
    MockMvc mvc;

    @Test
    void theAddressDoesNotExistAndPagesWork() throws Exception {
        mvc.perform(post("/mcp")).andExpect(status().isNotFound());
        mvc.perform(get("/profiles/new")).andExpect(status().isOk());
    }
}
