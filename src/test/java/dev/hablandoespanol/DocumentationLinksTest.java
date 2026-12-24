package dev.hablandoespanol;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Relative links and images in the README and in {@code docs/} point to files that exist. */
class DocumentationLinksTest {

    private static final Pattern LINK = Pattern.compile("\\]\\(([^)\\s]+)\\)|(?:src|href)=\"([^\"]+)\"");

    @Test
    void linksPointToExistingFiles() throws IOException {
        List<Path> documents = new ArrayList<>(List.of(Path.of("README.md")));
        try (Stream<Path> docs = Files.walk(Path.of("docs"))) {
            docs.filter(p -> p.toString().endsWith(".md")).forEach(documents::add);
        }

        assertThat(documents).hasSizeGreaterThan(10);
        assertThat(brokenLinks(documents)).isEmpty();
    }

    @Test
    void aLinkToAMissingFileIsFound(@TempDir Path dir) throws IOException {
        Path doc = Files.writeString(dir.resolve("a.md"), """
                [self](a.md) [part](a.md#part) [here](#part) [web](https://example.org/x) [gone](gone.md)
                <img src="gone.png" alt="">
                """);

        assertThat(brokenLinks(List.of(doc))).containsExactly(doc + ": gone.md", doc + ": gone.png");
    }

    private static List<String> brokenLinks(List<Path> documents) throws IOException {
        List<String> broken = new ArrayList<>();
        for (Path document : documents) {
            LINK.matcher(Files.readString(document)).results()
                    .map(m -> m.group(1) != null ? m.group(1) : m.group(2))
                    .filter(link -> !link.contains("://") && !link.startsWith("#") && !link.startsWith("mailto:"))
                    .filter(link -> !Files.exists(document.resolveSibling(link.replaceFirst("#.*", ""))))
                    .forEach(link -> broken.add(document + ": " + link));
        }
        return broken;
    }
}
