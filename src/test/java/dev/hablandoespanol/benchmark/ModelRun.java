package dev.hablandoespanol.benchmark;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * The stored answers of one model with one thinking level: a file whose first line describes the run and whose other
 * lines are answers, written one by one so that an interrupted run can continue.
 */
record ModelRun(Setup setup, List<Answer> answers) {

    /**
     * @param digest   identifies the exact model version
     * @param gpuShare the part of the model's weights on the graphics card, from 0 to 1, or {@code null} if unknown
     * @param gpuLayers the layers on the graphics card, such as "36/36"
     * @param instructionsFingerprint identifies the text of the instructions; missing in early runs
     */
    record Setup(String model, String thinking, String digest, String parameters, String quantization, double sizeGb,
                 Double gpuShare, String gpuLayers, String ollama, String instructions, String date,
                 String instructionsFingerprint) {
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    static void create(Path file, Setup setup) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, JSON.writeValueAsString(setup) + "\n", StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void append(Path file, Answer answer) {
        try {
            Files.writeString(file, JSON.writeValueAsString(answer) + "\n", StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static ModelRun read(Path file) {
        try {
            List<String> lines = Files.readAllLines(file);
            List<Answer> answers = new ArrayList<>();
            for (String line : lines.subList(1, lines.size())) {
                answers.add(JSON.readValue(line, new TypeReference<Answer>() {
                }));
            }
            return new ModelRun(JSON.readValue(lines.getFirst(), Setup.class), answers);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<ModelRun> readAll(Path directory) {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(f -> f.toString().endsWith(".jsonl")).sorted().map(ModelRun::read).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
