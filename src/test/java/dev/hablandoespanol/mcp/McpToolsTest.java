package dev.hablandoespanol.mcp;

import dev.hablandoespanol.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** What an assistant gets from the verb tools, through the protocol. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class McpToolsTest {

    @LocalServerPort
    int port;
    private McpTestClient client;

    @BeforeEach
    void connect() {
        client = new McpTestClient(port, Map.of());
    }

    @Test
    void everyToolIsReadOnlyAndDescribed() {
        JsonNode tools = client.result("tools/list", Map.of()).get("tools");

        assertThat(tools.valueStream().map(t -> t.get("name").asString())).contains("conjugate_verb", "identify_verb_form");
        for (JsonNode tool : tools) {
            String name = tool.get("name").asString();
            assertThat(tool.get("description").asString()).as(name).hasSizeGreaterThan(60);
            assertThat(tool.at("/annotations/readOnlyHint").asBoolean()).as(name).isTrue();
            assertThat(tool.at("/annotations/destructiveHint").asBoolean(true)).as(name).isFalse();
            assertThat(tool.has("outputSchema")).as(name).isTrue();
            tool.at("/inputSchema/properties").properties().forEach(p ->
                    assertThat(p.getValue().path("description").asString("")).as(name + "." + p.getKey()).isNotBlank());
        }
    }

    @Test
    void theModelSeesTheTensesItCanChoose() {
        JsonNode conjugate = client.result("tools/list", Map.of()).get("tools").valueStream()
                .filter(t -> t.get("name").asString().equals("conjugate_verb")).findFirst().orElseThrow();

        assertThat(conjugate.get("inputSchema").toString()).contains("PRETERITE", "PRESENT_SUBJUNCTIVE");
        assertThat(conjugate.at("/inputSchema/required").valueStream().map(JsonNode::asString)).containsExactly("infinitive");
    }

    @Test
    void oneTense() {
        JsonNode verb = structured("conjugate_verb", Map.of("infinitive", "dormir", "tense", "PRETERITE"));

        assertThat(verb.get("confirmed").asBoolean()).isTrue();
        assertThat(verb.get("tenses")).hasSize(1);
        JsonNode forms = verb.at("/tenses/0/forms");
        assertThat(forms).hasSize(6);
        assertThat(forms.get("ellos/ellas/ustedes").get(0).asString()).isEqualTo("durmieron");
    }

    @Test
    void allTensesWithVariantsAndMissingForms() {
        JsonNode tenses = structured("conjugate_verb", Map.of("infinitive", "levantarse")).get("tenses");

        assertThat(tenses).hasSize(15);
        assertThat(tenses.toString()).contains("me levantara", "me levantase", "levantaos");
        JsonNode orders = tenses.valueStream().filter(t -> t.get("tense").asString().equals("IMPERATIVE_AFFIRMATIVE"))
                .findFirst().orElseThrow();
        assertThat(orders.get("forms").has("yo")).isFalse();
    }

    @Test
    void verbOutsideTheCatalog() {
        JsonNode verb = structured("conjugate_verb", Map.of("infinitive", "googlear", "tense", "PRESENT_INDICATIVE"));

        assertThat(verb.get("confirmed").asBoolean()).isFalse();
        assertThat(verb.get("note").asString()).contains("not confirmed");
        assertThat(verb.at("/tenses/0/forms/yo/0").asString()).isEqualTo("googleo");
    }

    @Test
    void errorsSayWhatIsExpected() {
        assertThat(error("conjugate_verb", Map.of("infinitive", "mesa"))).contains("-ar, -er, -ir");
        assertThat(error("conjugate_verb", Map.of("infinitive", " "))).contains("1 to 60 characters");
        assertThat(error("identify_verb_form", Map.of("form", "a".repeat(61)))).contains("not a sentence");
        assertThat(error("conjugate_verb", Map.of("infinitive", "ir", "tense", "PAST"))).contains("PRETERITE");
    }

    @Test
    void formWithSeveralReadings() {
        JsonNode fue = structured("identify_verb_form", Map.of("form", "Fue"));

        assertThat(fue.get("status").asString()).isEqualTo("EXISTS");
        assertThat(fue.get("readings").valueStream().map(r -> r.get("infinitive").asString()))
                .containsExactlyInAnyOrder("ser", "ir");
    }

    @Test
    void inventedForm() {
        JsonNode form = structured("identify_verb_form", Map.of("form", "dormieron"));

        assertThat(form.get("status").asString()).isEqualTo("INVENTED");
        assertThat(form.at("/rightForms/0/form").asString()).isEqualTo("durmieron");
        assertThat(form.at("/rightForms/0/infinitive").asString()).isEqualTo("dormir");
    }

    @Test
    void anUnknownWordIsNotCalledWrong() {
        for (String word : List.of("dime", "hablando", "googleo")) {
            JsonNode form = structured("identify_verb_form", Map.of("form", word));
            assertThat(form.get("status").asString()).as(word).isEqualTo("UNKNOWN");
            assertThat(form.get("note").asString()).contains("does not mean that it is wrong");
        }
    }

    private JsonNode structured(String tool, Map<String, Object> arguments) {
        JsonNode result = client.call(tool, arguments);
        assertThat(result.path("isError").asBoolean(false)).as(result.toString()).isFalse();
        return result.get("structuredContent");
    }

    private String error(String tool, Map<String, Object> arguments) {
        var response = client.send("tools/call", Map.of("name", tool, "arguments", arguments));
        assertThat(response.body()).containsAnyOf("\"isError\":true", "\"error\":");
        return response.body();
    }
}
