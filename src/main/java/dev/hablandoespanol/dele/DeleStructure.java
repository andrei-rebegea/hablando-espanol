package dev.hablandoespanol.dele;

import dev.hablandoespanol.dele.internal.DeleStructureLoader;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The described DELE exams. Immutable; the default instance is loaded from {@code dele/dele-structure.yaml}. */
public final class DeleStructure {

    public static final String DEFAULT_RESOURCE = "dele/dele-structure.yaml";

    private final Map<DeleLevel, DeleExam> exams;
    private final Map<String, TaskReference> tasks;

    public DeleStructure(List<DeleExam> exams) {
        var byLevel = new EnumMap<DeleLevel, DeleExam>(DeleLevel.class);
        var byId = new LinkedHashMap<String, TaskReference>();
        for (DeleExam exam : exams) {
            if (byLevel.put(exam.level(), exam) != null) {
                throw new IllegalArgumentException("DELE " + exam.level() + " is described twice");
            }
            for (DeleTest test : exam.tests()) {
                for (DeleTask task : test.tasks()) {
                    if (byId.put(task.id(), new TaskReference(exam, test, task)) != null) {
                        throw new IllegalArgumentException("Duplicate DELE task id " + task.id());
                    }
                }
            }
        }
        this.exams = Map.copyOf(byLevel);
        this.tasks = Map.copyOf(byId);
    }

    public static DeleStructure loadDefault() {
        return DeleStructureLoader.loadResource(DEFAULT_RESOURCE);
    }

    public static DeleStructure load(InputStream in) {
        return DeleStructureLoader.load(in);
    }

    /** The exam of a level. */
    public DeleExam exam(DeleLevel level) {
        DeleExam exam = exams.get(level);
        if (exam == null) {
            throw new IllegalArgumentException("DELE " + level + " is not described");
        }
        return exam;
    }

    public List<DeleExam> exams() {
        return List.of(DeleLevel.values()).stream().filter(exams::containsKey).map(exams::get).toList();
    }

    public Optional<TaskReference> findTask(String id) {
        return Optional.ofNullable(tasks.get(id));
    }

    /**
     * @throws UnknownDeleTaskException when no such task exists
     */
    public TaskReference task(String id) {
        return findTask(id).orElseThrow(() -> new UnknownDeleTaskException(id));
    }

    /** Every level, test and task entry not verified against an official document, in document order. */
    public List<UnverifiedEntry> unverified() {
        List<UnverifiedEntry> result = new ArrayList<>();
        for (DeleExam exam : exams()) {
            if (!exam.provenance().verified()) {
                result.add(new UnverifiedEntry(exam.level().name(), exam.provenance()));
            }
            for (DeleTest test : exam.tests()) {
                if (!test.provenance().verified()) {
                    result.add(new UnverifiedEntry(exam.level() + "." + test.id(), test.provenance()));
                }
                for (DeleTask task : test.tasks()) {
                    if (!task.provenance().verified()) {
                        result.add(new UnverifiedEntry(task.id(), task.provenance()));
                    }
                }
            }
        }
        return result;
    }
}
