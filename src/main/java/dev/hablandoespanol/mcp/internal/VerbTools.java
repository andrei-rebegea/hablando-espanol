package dev.hablandoespanol.mcp.internal;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import dev.hablandoespanol.conjugation.ConjugatedForm;
import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.RecognisedForm;
import dev.hablandoespanol.conjugation.RegularisedForm;
import dev.hablandoespanol.conjugation.Tense;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Facts about verb forms, from the conjugation engine. The descriptions are read by a language model: they say when to
 * use a tool and what an answer does not mean. The server checks every answer against the published schema, where no
 * field may be null.
 */
@Component
class VerbTools {

    private static final int MAX_LENGTH = 60;

    private final ConjugationEngine engine;

    VerbTools(ConjugationEngine engine) {
        this.engine = engine;
    }

    @McpTool(name = "conjugate_verb", title = "Conjugate a Spanish verb", description = """
            The forms of a Spanish verb by tense and person, in Castilian Spanish with "vosotros". Use it whenever you \
            write, teach or correct a verb form, also when you feel sure: the forms come from rules, not from memory.""",
            generateOutputSchema = true, annotations = @McpTool.McpAnnotations(title = "Conjugate a Spanish verb",
            readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    Conjugation conjugate(
            @McpToolParam(description = "The infinitive, for example \"dormir\" or \"levantarse\"") String infinitive,
            @McpToolParam(required = false, description = "One tense. Leave it out only if you need all of them.") Tense tense) {
        Paradigm paradigm = engine.paradigm(checked(infinitive));
        List<TenseForms> tenses = Arrays.stream(Tense.values()).filter(t -> tense == null || t == tense)
                .map(t -> new TenseForms(t, t.spanishName(), forms(paradigm, t))).toList();
        return new Conjugation(paradigm.infinitive(), paradigm.inCatalog(), paradigm.inCatalog()
                ? "The verb is in the catalog."
                : "This verb is not in the catalog. The forms follow the regular pattern and are not confirmed: the verb"
                + " may be irregular or may not exist.", paradigm.gerund(), paradigm.participle(), tenses);
    }

    @McpTool(name = "identify_verb_form", title = "Identify a Spanish verb form", description = """
            Which verb, tense and person a written Spanish form can be, and whether it is an invented form such as \
            "dormieron" (right: "durmieron"). Use it to check a form that a learner wrote. It looks at one form without \
            its sentence, so an existing form can still be the wrong choice there.""",
            generateOutputSchema = true, annotations = @McpTool.McpAnnotations(title = "Identify a Spanish verb form",
            readOnlyHint = true, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    Identification identify(@McpToolParam(description = "One verb form with its accents, for example \"fue\"; compound "
            + "forms whole, for example \"he escrito\"") String form) {
        String written = checked(form);
        List<Reading> readings = engine.recognise(written).stream().map(Reading::of).toList();
        if (!readings.isEmpty()) {
            return new Identification(written, Status.EXISTS, readings, List.of(),
                    "The form exists. Whether it is the right one depends on the sentence.");
        }
        List<RegularisedForm> invented = engine.regularised(written);
        if (!invented.isEmpty()) {
            return new Identification(written, Status.INVENTED, List.of(),
                    invented.stream().map(r -> new RightForm(r.right(), r.infinitive())).distinct().toList(),
                    "The form does not exist: it follows the regular pattern of an irregular verb.");
        }
        return new Identification(written, Status.UNKNOWN, List.of(), List.of(),
                "Not found, which does not mean that it is wrong. The verb may be missing from the catalog. Infinitives,"
                        + " gerunds, participles and forms with an attached pronoun (\"dime\") are not looked up. If you"
                        + " know the verb, compare with conjugate_verb.");
    }

    private static Map<String, List<String>> forms(Paradigm paradigm, Tense tense) {
        Map<String, List<String>> forms = new LinkedHashMap<>();
        for (Person person : Person.values()) {
            ConjugatedForm form = paradigm.form(tense, person);
            if (form.exists()) {
                forms.put(person.label(), form.texts());
            }
        }
        return forms;
    }

    /** The message goes back to the model, which can correct its call. */
    private static String checked(String text) {
        String clean = text == null ? "" : text.strip().replaceAll("\\s+", " ");
        if (clean.isEmpty() || clean.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Give one verb of 1 to " + MAX_LENGTH + " characters, not a sentence");
        }
        return clean;
    }

    record Conjugation(String infinitive,
                       @JsonPropertyDescription("false: conjugated as a regular verb, not confirmed") boolean confirmed,
                       String note, String gerund, String participle, List<TenseForms> tenses) {
    }

    record TenseForms(Tense tense, String spanishName,
                      @JsonPropertyDescription("By person. Several forms are all correct; a person without a form is left out.")
                      Map<String, List<String>> forms) {
    }

    enum Status { EXISTS, INVENTED, UNKNOWN }

    record Identification(String form, Status status,
                          @JsonPropertyDescription("Everything the form can be") List<Reading> readings,
                          @JsonPropertyDescription("For an invented form: what is right") List<RightForm> rightForms,
                          String note) {
    }

    record Reading(String infinitive, Tense tense, String spanishName, String person) {
        static Reading of(RecognisedForm f) {
            return new Reading(f.infinitive(), f.tense(), f.tense().spanishName(), f.person().label());
        }
    }

    record RightForm(String form, String infinitive) {
    }
}
