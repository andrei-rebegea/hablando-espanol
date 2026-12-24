package dev.hablandoespanol.mcp;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.Map;

/** Speaks the 2026-07-28 revision of MCP by hand, so that the tests see what an assistant sees. */
class McpTestClient {

    static final String VERSION = "2026-07-28";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final HttpClient http = HttpClient.newHttpClient();
    private final int port;
    private final Map<String, String> headers;

    McpTestClient(int port, Map<String, String> headers) {
        this.port = port;
        this.headers = headers;
    }

    /** The result of a request that must succeed. */
    JsonNode result(String method, Map<String, Object> params) {
        HttpResponse<String> response = send(method, params);
        JsonNode body = JSON.readTree(response.body());
        if (response.statusCode() != 200 || !body.has("result")) {
            throw new AssertionError(response.statusCode() + " " + response.body());
        }
        return body.get("result");
    }

    JsonNode call(String tool, Map<String, Object> arguments) {
        return result("tools/call", Map.of("name", tool, "arguments", arguments));
    }

    HttpResponse<String> send(String method, Map<String, Object> params) {
        Map<String, Object> all = new LinkedHashMap<>(params);
        all.put("_meta", Map.of("io.modelcontextprotocol/protocolVersion", VERSION,
                "io.modelcontextprotocol/clientInfo", Map.of("name", "test", "version", "1"),
                "io.modelcontextprotocol/clientCapabilities", Map.of()));
        String body = JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", 1, "method", method, "params", all));
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/mcp"))
                .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
                .header("MCP-Protocol-Version", VERSION).header("Mcp-Method", method)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        Object name = params.getOrDefault("name", params.get("uri"));
        if (name != null) {
            request.header("Mcp-Name", name.toString());
        }
        headers.forEach(request::header);
        try {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
