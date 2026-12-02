package com.hotel.api.ai;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Drafts a Gherkin feature from a plain-English requirement, using <b>only the step definitions that
 * already exist</b> in this framework, so the draft runs without new glue code.
 *
 * <pre>
 * mvn -q compile exec:java -Dai.requirement="A guest books the first room for 3 nights and sees the confirmation"
 * </pre>
 *
 * The draft is written to {@code src/test/resources/features/drafts/} with the {@code @draft} tag so
 * it is excluded from the default run until reviewed. Requires {@code ANTHROPIC_API_KEY}.
 */
public final class ScenarioDrafter {

    private static final Pattern STEP = Pattern.compile("@(Given|When|Then|And|But)\\(\"((?:[^\"\\\\]|\\\\.)*)\"\\)");

    private ScenarioDrafter() {
    }

    public static void main(String[] args) throws IOException {
        String requirement = System.getProperty("ai.requirement", String.join(" ", args)).trim();
        if (requirement.isEmpty()) {
            System.err.println("Usage: mvn -q compile exec:java -Dai.requirement=\"<what the scenario should verify>\"");
            System.exit(2);
        }
        AiAssistant ai = AiAssistant.get();
        if (!ai.isOnline()) {
            System.err.println("ANTHROPIC_API_KEY is not set: the drafter needs Claude. Nothing written.");
            System.exit(3);
        }

        List<String> steps = existingSteps(Path.of("src/test/java"));
        List<String> examples = existingFeatures(Path.of("src/test/resources/features"));

        String system = """
                You write Cucumber Gherkin scenarios for an existing REST Assured API test framework.
                Use ONLY step texts from the provided list (Cucumber expressions: {int} is a number, {string} is a
                quoted string, a trailing colon means the step takes a data table). Do not invent steps.
                Output a complete .feature file only: a tag line "@draft", a Feature line, one or more Scenarios.
                Match the style of the example features. No explanations, no code fences.""";
        String user = "Requirement:\n" + requirement
                + "\n\nAvailable steps:\n- " + String.join("\n- ", steps)
                + "\n\nExample features for style:\n" + String.join("\n\n", examples);

        String feature = ai.ask(system, user, 4096).map(AiAssistant::unfence).orElse(null);
        if (feature == null || !feature.contains("Feature:")) {
            System.err.println("Claude did not return a feature file. Nothing written.");
            System.exit(4);
        }
        String slug = requirement.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (slug.length() > 60) {
            slug = slug.substring(0, 60);
        }
        Path out = Path.of("src/test/resources/features/drafts", slug + ".feature");
        Files.createDirectories(out.getParent());
        Files.writeString(out, feature + "\n");
        System.out.println("Draft written to " + out + "\n\n" + feature + "\n\n" + ai.usageSummary()
                + "\nReview it, then run: mvn test \"-Dcucumber.filter.tags=@draft\" -Dcucumber.features=src/test/resources/features/drafts");
    }

    static List<String> existingSteps(Path root) throws IOException {
        List<String> steps = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                Matcher m = STEP.matcher(Files.readString(p));
                while (m.find()) {
                    steps.add(m.group(1) + " " + m.group(2).replace("\\\"", "\""));
                }
            }
        }
        return steps;
    }

    static List<String> existingFeatures(Path root) throws IOException {
        List<String> features = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root, 1)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".feature")).limit(2).toList()) {
                features.add(Files.readString(p));
            }
        }
        return features;
    }
}
