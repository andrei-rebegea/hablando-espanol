package dev.hablandoespanol.questions.internal;

import java.util.List;

/**
 * An answer prepared for the page, with everything that code can add to it.
 *
 * @param parts    the text; Spanish parts are emphasised
 * @param forms    verb forms of the answer with their possible readings, without those in the tables
 * @param warnings forms that do not exist, with the right ones: "dormieron → durmieron"
 * @param tables   what the model asked the conjugation engine
 */
public record AnswerDetails(List<Part> parts, List<Form> forms, List<String> warnings, List<Table> tables) {

    public record Part(String text, boolean spanish) {
    }

    /** @param readings such as "llegar, pretérito pluscuamperfecto, nosotros" */
    public record Form(String text, List<String> readings) {
    }

    /** @param confirmed whether the verb is in the catalog; otherwise the forms are the regular ones */
    public record Table(String infinitive, boolean confirmed, List<String> tenses, List<Row> rows) {
    }

    /** One person; a form that does not exist is "–". */
    public record Row(String person, List<String> forms) {
    }
}
