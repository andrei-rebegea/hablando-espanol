package dev.hablandoespanol.questions.internal;

import dev.hablandoespanol.conjugation.ConjugationEngine;
import dev.hablandoespanol.conjugation.Paradigm;
import dev.hablandoespanol.conjugation.Person;
import dev.hablandoespanol.conjugation.RecognisedForm;
import dev.hablandoespanol.conjugation.RegularisedForm;
import dev.hablandoespanol.conjugation.Tense;
import dev.hablandoespanol.questions.internal.AnswerDetails.Form;
import dev.hablandoespanol.questions.internal.AnswerDetails.Part;
import dev.hablandoespanol.questions.internal.AnswerDetails.Row;
import dev.hablandoespanol.questions.internal.AnswerDetails.Table;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Adds to an answer what the conjugation engine knows: what each verb form can be, which forms do not exist, and the
 * tables. It cannot say whether a form is the right one for the question.
 */
@Component("grammarAnswerChecker")   // drills have an AnswerChecker too
public class AnswerChecker {

    private static final Locale SPANISH = Locale.of("es");
    private static final Pattern SPANISH_PART = Pattern.compile("\\*+([^*\\n]+)\\*+");
    /** Not an ending such as "-íamos" or "habl-". */
    private static final Pattern WORD = Pattern.compile("(?<![\\p{L}-])\\p{L}+(?![\\p{L}-])");
    private static final int LONGEST_FORM = 3;
    private static final int TENSES_PER_TABLE = 3;
    /** Common words that are also verb forms, but hardly ever meant as such. */
    private static final Set<String> OTHER_WORDS = Set.of("para", "como", "entre", "sobre", "nada", "casa", "una",
            "uno", "cerca", "bajo", "cuenta", "trabajo", "ayuda", "compra", "cena", "comida", "este", "esta");

    private final ConjugationEngine engine;

    public AnswerChecker(ConjugationEngine engine) {
        this.engine = engine;
    }

    /** @param castilian whether the learner uses "vosotros" */
    public AnswerDetails details(String answer, List<String> calls, boolean castilian) {
        List<Part> parts = parts(answer);
        Map<String, Set<Tense>> asked = asked(calls);
        List<Table> tables = new ArrayList<>();
        asked.forEach((verb, tenses) -> tables.addAll(tables(engine.paradigm(verb), List.copyOf(tenses), castilian)));

        Map<String, List<RecognisedForm>> forms = new LinkedHashMap<>();
        Set<String> warnings = new LinkedHashSet<>();
        for (Part part : parts) {
            if (part.spanish()) {
                check(part.text(), forms, warnings);
            }
        }
        List<Form> shown = forms.entrySet().stream()
                .filter(e -> e.getValue().stream().noneMatch(r -> asked.getOrDefault(r.infinitive(), Set.of()).contains(r.tense())))
                .map(e -> new Form(e.getKey(), readings(e.getValue()))).toList();
        return new AnswerDetails(parts, shown, List.copyOf(warnings), tables);
    }

    static List<Part> parts(String answer) {
        List<Part> parts = new ArrayList<>();
        Matcher m = SPANISH_PART.matcher(answer);
        int end = 0;
        while (m.find()) {
            if (m.start() > end) {
                parts.add(new Part(answer.substring(end, m.start()), false));
            }
            parts.add(new Part(m.group(1), true));
            end = m.end();
        }
        if (end < answer.length()) {
            parts.add(new Part(answer.substring(end), false));
        }
        return parts;
    }

    private void check(String text, Map<String, List<RecognisedForm>> forms, Set<String> warnings) {
        List<String> words = WORD.matcher(text.toLowerCase(SPANISH)).results().map(m -> m.group()).toList();
        for (int i = 0; i < words.size(); ) {
            int length = Math.min(LONGEST_FORM, words.size() - i);
            for (; length > 0; length--) {
                String form = String.join(" ", words.subList(i, i + length));
                List<RecognisedForm> readings = length == 1 && OTHER_WORDS.contains(form) ? List.of() : engine.recognise(form);
                if (!readings.isEmpty()) {
                    forms.putIfAbsent(form, readings);
                    break;
                }
            }
            if (length == 0) {
                warn(words.get(i), warnings);
            }
            i += Math.max(1, length);
        }
    }

    private void warn(String word, Set<String> warnings) {
        // As a regular verb, "ir" would consist of endings only, so an ending on its own ("imos") is not a mistake.
        String right = engine.regularised(word).stream().filter(r -> !r.infinitive().equals("ir"))
                .map(RegularisedForm::right).distinct().collect(Collectors.joining(" / "));
        if (!right.isEmpty() && engine.recognise(word).isEmpty()) {
            warnings.add(word + " → " + right);
        }
    }

    /** One line per verb and tense, with all persons: "llegar, pretérito imperfecto, yo / él/ella/usted". */
    private static List<String> readings(List<RecognisedForm> readings) {
        Map<String, List<String>> persons = new LinkedHashMap<>();
        readings.forEach(r -> persons.computeIfAbsent(r.infinitive() + ", " + r.tense().spanishName(),
                k -> new ArrayList<>()).add(r.person().label()));
        return persons.entrySet().stream().map(e -> e.getKey() + ", " + String.join(" / ", e.getValue())).toList();
    }

    /** The verbs and tenses of the calls that the engine could answer. */
    private Map<String, Set<Tense>> asked(List<String> calls) {
        Map<String, Set<Tense>> asked = new LinkedHashMap<>();
        for (String call : calls) {
            int space = call.lastIndexOf(' ');
            if (space < 1) {
                continue;
            }
            String tense = call.substring(space + 1);
            try {
                String verb = engine.paradigm(call.substring(0, space).strip()).infinitive();
                Set<Tense> wanted = tense.equals("all") ? EnumSet.allOf(Tense.class) : EnumSet.of(Tense.valueOf(tense));
                asked.computeIfAbsent(verb, k -> EnumSet.noneOf(Tense.class)).addAll(wanted);
            } catch (IllegalArgumentException e) {
                // The model asked for something that is not a verb or a tense, and was told so.
            }
        }
        return asked;
    }

    private static List<Table> tables(Paradigm paradigm, List<Tense> tenses, boolean castilian) {
        List<Table> tables = new ArrayList<>();
        for (int i = 0; i < tenses.size(); i += TENSES_PER_TABLE) {
            List<Tense> some = tenses.subList(i, Math.min(i + TENSES_PER_TABLE, tenses.size()));
            tables.add(new Table(paradigm.infinitive(), paradigm.inCatalog(),
                    some.stream().map(Tense::spanishName).toList(),
                    Arrays.stream(Person.values()).filter(p -> castilian || p != Person.VOSOTROS)
                            .map(p -> new Row(p.label(), some.stream().map(t -> paradigm.form(t, p).exists()
                                    ? String.join(" / ", paradigm.form(t, p).texts()) : "–").toList())).toList()));
        }
        return tables;
    }
}
