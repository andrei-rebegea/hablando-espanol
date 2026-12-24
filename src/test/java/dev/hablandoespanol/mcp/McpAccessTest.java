package dev.hablandoespanol.mcp;

import dev.hablandoespanol.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who may talk to the MCP server. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class McpAccessTest {

    @LocalServerPort
    int port;
    @Autowired
    MockMvc mvc;

    @Test
    void aLocalProgramDiscoversTheServer() {
        var found = new McpTestClient(port, Map.of()).result("server/discover", Map.of());

        assertThat(found.toString()).contains("hablando-espanol", McpTestClient.VERSION, "Check verb forms with the tools");
    }

    @Test
    void aWebPageIsRefused() {
        for (String origin : new String[]{"https://example.org", "http://localhost:" + port, "null"}) {
            assertThat(new McpTestClient(port, Map.of("Origin", origin)).send("server/discover", Map.of()).statusCode())
                    .as(origin).isEqualTo(403);
        }
    }

    /** Written by hand: Java's HTTP client does not let a program choose the Host header. */
    @ParameterizedTest
    @CsvSource({"/mcp, evil.example, 403", "/%6Dcp, evil.example, 403", "/mcp;x=1, evil.example, 403",
            "/mcp, localhost.evil.example, 403", "/mcp, 192.168.1.20, 403",
            // A local name passes the filter; the transport then refuses the empty message.
            "/mcp, localhost, 400", "/mcp, 127.0.0.1:8080, 400", "/mcp, [::1]:8080, 400"})
    void onlyLocalNamesAreAnswered(String path, String host, int expected) throws IOException {
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.getOutputStream().write(("POST " + path + " HTTP/1.1\r\nHost: " + host
                    + "\r\nContent-Type: application/json\r\nAccept: application/json, text/event-stream"
                    + "\r\nContent-Length: 2\r\nConnection: close\r\n\r\n{}").getBytes(StandardCharsets.US_ASCII));
            String answer = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertThat(answer).startsWith("HTTP/1.1 " + expected);
        }
    }

    @Test
    void anotherDeviceOpensPagesButNotTheServer() throws Exception {
        RequestPostProcessor tablet = request -> {
            request.setRemoteAddr("192.168.1.20");
            return request;
        };
        mvc.perform(post("/mcp").with(tablet)).andExpect(status().isForbidden());
        mvc.perform(get("/profiles/new").with(tablet)).andExpect(status().isOk());
    }
}
