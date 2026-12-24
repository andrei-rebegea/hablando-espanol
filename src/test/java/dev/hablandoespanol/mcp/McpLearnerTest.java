package dev.hablandoespanol.mcp;

import dev.hablandoespanol.TestcontainersConfiguration;
import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.ProfileDraft;
import dev.hablandoespanol.profile.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The learner's mistakes, the lessons and the prompt, through the protocol, with two learners in the database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class McpLearnerTest {

    @LocalServerPort
    int port;
    @Autowired
    ProfileService profiles;
    @Autowired
    JdbcTemplate jdbc;

    private long elena;
    private long stefan;
    private int written;

    @BeforeEach
    void twoLearners() {
        jdbc.update("DELETE FROM profile");
        written = 0;
        elena = learner("Elena", true);
        stefan = learner("Ștefan 100%", false);
        for (int i = 1; i <= 5; i++) {
            sentence(elena, "Gracias para todo " + i + ".", "Gracias por todo " + i + ".", "PREPOSITION", "NOT_CHECKED", false);
        }
        sentence(elena, "Levanto a las seis.", "Me levanto a las seis.", "PRONOUN", "NOT_CHECKED", false);
        sentence(elena, "Ducho cada día.", "Me ducho cada día.", "PRONOUN", "NOT_CHECKED", false);
        sentence(elena, "Reported sentence.", "Changed.", "PREPOSITION", "NOT_CHECKED", true);
        sentence(elena, "Uncertain sentence.", "Changed.", "TENSE", "UNCERTAIN", false);
        sentence(stefan, "Secreto de Stefan.", "El secreto de Stefan.", "ARTICLE_GENDER", "NOT_CHECKED", false);
        jdbc.update("""
                INSERT INTO drill_answer (profile_id, lesson_id, item_number, verb, tense, person, answer, outcome, expected, answered_at)
                VALUES (?, 'a2-04', 1, 'dormir', 'PRESENT_INDICATIVE', 'YO', 'dormo', 'WRONG', 'duermo', now() - interval '3 days')""", elena);
    }

    @Test
    void mistakesOfTheConnectedLearner() {
        JsonNode mistakes = mistakes("elena");

        assertThat(mistakes.get("sentencesWritten").asInt()).isEqualTo(9);
        JsonNode categories = mistakes.get("written");
        assertThat(categories.valueStream().map(c -> c.get("category").asString() + " " + c.get("count").asInt()))
                .containsExactly("PREPOSITION 5", "PRONOUN 2");
        assertThat(categories.at("/0/examples").valueStream().map(e -> e.get("written").asString()))
                .containsExactly("Gracias para todo 5.", "Gracias para todo 4.", "Gracias para todo 3.");
        assertThat(mistakes.at("/drillVerbs/0/infinitive").asString()).isEqualTo("dormir");
        assertThat(mistakes.at("/drillVerbs/0/rightForms/0").asString()).isEqualTo("duermo");
        assertThat(mistakes.get("reviewsDue").asInt()).isEqualTo(1);
        assertThat(mistakes.toString()).doesNotContain("Reported", "Uncertain", "Stefan", "Ștefan");
    }

    @Test
    void aNameThatIsNotAscii() {
        JsonNode mistakes = mistakes("%C8%98tefan%20100%25");

        assertThat(mistakes.toString()).contains("Secreto de Stefan").doesNotContain("Gracias", "dormir");
    }

    @Test
    void anArgumentCannotChooseAnotherLearner() {
        for (String argument : List.of("learner", "X-Learner", "profileId", "request")) {
            var answer = client("Elena").send("tools/call",
                    Map.of("name", "get_my_mistakes", "arguments", Map.of(argument, "Ștefan 100%")));
            assertThat(answer.body()).as(argument).doesNotContain("Secreto");
        }
        JsonNode tool = client("Elena").result("tools/list", Map.of()).get("tools").valueStream()
                .filter(t -> t.get("name").asString().equals("get_my_mistakes")).findFirst().orElseThrow();
        assertThat(tool.at("/inputSchema/properties")).isEmpty();
    }

    @Test
    void withoutALearnerOnlyTheirDataIsRefused() {
        var nobody = new McpTestClient(port, Map.of());

        JsonNode refused = nobody.call("get_my_mistakes", Map.of());
        assertThat(refused.get("isError").asBoolean()).isTrue();
        assertThat(refused.toString()).contains("X-Learner", "do not guess").doesNotContain("Elena", "Ștefan");
        assertThat(nobody.call("identify_verb_form", Map.of("form", "fue")).get("isError").asBoolean()).isFalse();
        assertThat(lesson(nobody, "a2-04")).contains("vosotros");
    }

    @Test
    void anUnknownLearnerIsRefusedWithoutNamingOthers() {
        for (String name : List.of("Maria", "%", "%ZZ", "Elena%00", "' OR 1=1")) {
            JsonNode refused = client(name).call("get_my_mistakes", Map.of());
            assertThat(refused.get("isError").asBoolean()).as(name).isTrue();
            assertThat(refused.toString()).contains("does not exist").doesNotContain("Ștefan", "Gracias", "Secreto");
        }
    }

    @Test
    void nothingRecordedIsNotAnError() {
        learner("Nou", true);

        JsonNode mistakes = mistakes("Nou");

        assertThat(mistakes.get("note").asString()).contains("not practised yet");
        assertThat(mistakes.get("written")).isEmpty();
    }

    @Test
    void lessonsAreResources() {
        JsonNode resources = client("Elena").result("resources/list", Map.of()).get("resources");

        assertThat(resources).hasSize(46);
        assertThat(resources.at("/0/uri").asString()).isEqualTo("lesson://a2-01");
        String lesson = lesson(client("Elena"), "a2-04");
        assertThat(lesson).contains("o > ue", "Tema: În vacanță", "| yo | puedo |", "| vosotros | podéis |", "¿Puedes ayudarme? = ")
                .doesNotContain("*");
        assertThat(lesson(client("%C8%98tefan%20100%25"), "a2-04")).doesNotContain("vosotros", "podéis");
        assertThat(client("Elena").send("resources/read", Map.of("uri", "lesson://x9-99")).body()).contains("\"error\"");
    }

    @Test
    void thePromptNamesExistingTools() {
        var client = client("Elena");
        JsonNode prompts = client.result("prompts/list", Map.of()).get("prompts");
        assertThat(prompts.valueStream().map(p -> p.get("name").asString())).containsExactly("practise_my_mistakes");

        String text = client.result("prompts/get", Map.of("name", "practise_my_mistakes")).toString();

        List<String> tools = client.result("tools/list", Map.of()).get("tools").valueStream()
                .map(t -> t.get("name").asString()).toList();
        assertThat(tools).containsExactlyInAnyOrder("conjugate_verb", "identify_verb_form", "get_my_mistakes");
        assertThat(text).contains(tools).contains("Romanian", "\"role\":\"user\"").doesNotContain("Elena");
    }

    private McpTestClient client(String learner) {
        return new McpTestClient(port, Map.of("X-Learner", learner));
    }

    private JsonNode mistakes(String learner) {
        JsonNode result = client(learner).call("get_my_mistakes", Map.of());
        assertThat(result.get("isError").asBoolean()).as(result.toString()).isFalse();
        return result.get("structuredContent");
    }

    private static String lesson(McpTestClient client, String id) {
        return client.result("resources/read", Map.of("uri", "lesson://" + id)).at("/contents/0/text").asString();
    }

    private long learner(String name, boolean castilian) {
        return profiles.create(new ProfileDraft(name, CefrLevel.A2, CefrLevel.B2, LocalDate.now().plusYears(1), castilian)).id();
    }

    private void sentence(long profile, String original, String corrected, String category, String check, boolean reported) {
        Long id = jdbc.queryForObject("""
                INSERT INTO writing_sentence (profile_id, lesson_id, original, corrected, explanation, state, reported, written_at)
                VALUES (?, 'a2-04', ?, ?, 'x', 'CORRECTED', ?, now() + ? * interval '1 second') RETURNING id""", Long.class,
                profile, original, corrected, reported, written++);
        jdbc.update("""
                INSERT INTO writing_mistake (sentence_id, position, original, corrected, category, form_check)
                VALUES (?, 0, 'a', 'b', ?, ?)""", id, category, check);
    }
}
