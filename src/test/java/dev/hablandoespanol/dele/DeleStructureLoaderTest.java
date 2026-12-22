package dev.hablandoespanol.dele;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Validation of the data file format, on small inline documents. */
class DeleStructureLoaderTest {

    private static final String SOURCES = """
            sources:
              cervantes: {title: "Official", official: true}
              blog: {title: "A blog", official: false}
            """;

    private static String test(String id, String skill, int group, String extra) {
        return """
                      %s:
                        name: "Test %s"
                        skills: [%s]
                        minutes: 30
                        points: 25
                        group: %d
                        source: cervantes
                        verified: true
                %s
                        tasks:
                          T1: {type: t, description: "Some task", source: blog, verified: false}
                """.formatted(id, id, skill, group, extra);
    }

    private static String level(String tests) {
        return SOURCES + """
                levels:
                  B2:
                    source: cervantes
                    verified: true
                    pass: {total: 60, group-minimum: 30}
                    tests:
                """ + tests;
    }

    private static String validTests() {
        return test("P1", "reading", 1, "") + test("P2", "listening", 2, "") + test("P3", "writing", 1, "")
                + test("P4", "speaking", 2, "");
    }

    private static DeleStructure load(String yaml) {
        return DeleStructure.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void loadsAValidDocument() {
        DeleStructure s = load(level(validTests()));
        assertThat(s.task("B2.P3.T1").test().primarySkill()).isEqualTo(Skill.WRITING);
        assertThat(s.unverified()).extracting(UnverifiedEntry::path)
                .containsExactly("B2.P1.T1", "B2.P2.T1", "B2.P3.T1", "B2.P4.T1");
    }

    @Test
    void rejectsUnknownSource() {
        assertThatThrownBy(() -> load(level(validTests().replaceFirst("source: cervantes", "source: nowhere"))))
                .hasMessageContaining("B2.P1").hasMessageContaining("unknown source nowhere");
    }

    @Test
    void rejectsVerifiedEntryWithUnofficialSource() {
        String yaml = level(validTests()).replaceFirst("source: blog, verified: false", "source: blog, verified: true");
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("B2.P1.T1").hasMessageContaining("official");
    }

    @Test
    void rejectsMissingVerifiedFlag() {
        String yaml = level(validTests()).replaceFirst(", verified: false}", "}");
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("missing verified");
    }

    @Test
    void rejectsTestsOutOfOrder() {
        String tests = test("P1", "reading", 1, "") + test("P3", "writing", 1, "");
        assertThatThrownBy(() -> load(level(tests))).hasMessageContaining("expected test P2 but found P3");
    }

    @Test
    void rejectsAGroupWithoutTests() {
        String tests = test("P1", "reading", 1, "") + test("P2", "listening", 1, "")
                + test("P3", "writing", 1, "") + test("P4", "speaking", 1, "");
        assertThatThrownBy(() -> load(level(tests))).hasMessageContaining("group 2 has no test");
    }

    @Test
    void rejectsUnknownKeysAndSkills() {
        assertThatThrownBy(() -> load(level(validTests().replaceFirst("minutes: 30", "minutos: 30"))))
                .hasMessageContaining("unknown key minutos");
        assertThatThrownBy(() -> load(level(validTests().replaceFirst("\\[reading]", "[singing]"))))
                .hasMessageContaining("Unknown skill: singing");
    }

    @Test
    void integratedTestNeedsAPrimarySkill() {
        String yaml = level(validTests().replaceFirst("\\[writing]", "[listening, writing]"));
        assertThatThrownBy(() -> load(yaml)).hasMessageContaining("needs a primary-skill");
    }
}
