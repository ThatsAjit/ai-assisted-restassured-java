package com.hotel.api.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hotel.api.config.ConfigReader;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads a value out of a JSON response by its expected path and, when the path no longer exists
 * (the API renamed or moved a field), asks Claude for the current path based on the <i>intent</i>
 * of the value ("the booking id", "guest first name") and the actual response body. A healed path
 * is verified against the response, cached for the run (and written to {@code target/ai/field-heals.json}
 * for review) and recorded so the Cucumber report shows every heal.
 *
 * <p>Offline (no API key) the intent and the broken path are matched against every key in the
 * response by normalised name (case, spaces, underscores and dashes ignored), so the suite still passes.
 */
public final class SelfHealingFields {

    private static final Logger LOG = LoggerFactory.getLogger(SelfHealingFields.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Map<String, String> CACHE = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final ThreadLocal<List<HealEvent>> EVENTS = ThreadLocal.withInitial(ArrayList::new);

    /** One healed field path: what was asked for, what replaced it, and who decided. */
    public record HealEvent(String intent, String original, String healed, String source, String reason) {
        public String describe() {
            return String.format("[%s] \"%s\": %s  ->  %s (%s)", source, intent, original, healed, reason);
        }
    }

    private SelfHealingFields() {
    }

    public static List<HealEvent> events() {
        return Collections.unmodifiableList(EVENTS.get());
    }

    public static void reset() {
        EVENTS.get().clear();
    }

    public static boolean isHealed(String originalPath) {
        return CACHE.containsKey(originalPath);
    }

    /** The path currently used for an expected path (the original, or its healed replacement). */
    public static String resolve(String originalPath) {
        return CACHE.getOrDefault(originalPath, originalPath);
    }

    /**
     * Returns the value at {@code path}, healing the path when it resolves to nothing.
     *
     * @throws AssertionError when neither the original nor any healed path resolves, with the intent in the message
     */
    public static Object read(Response response, String path, String intent) {
        Object value = tryPath(response, resolve(path));
        if (value != null) {
            return value;
        }
        if (!resolve(path).equals(path)) {
            CACHE.remove(path);
            value = tryPath(response, path);
            if (value != null) {
                return value;
            }
        }
        String healed = heal(response, path, intent);
        return tryPath(response, healed);
    }

    private static Object tryPath(Response response, String path) {
        try {
            return response.path(path);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String heal(Response response, String path, String intent) {
        AiAssistant ai = AiAssistant.get();
        if (ai.isOnline()) {
            String byAi = healWithClaude(response, ai, path, intent);
            if (byAi != null) {
                return byAi;
            }
        }
        String byHeuristic = healWithHeuristics(response, path, intent);
        if (byHeuristic != null) {
            return byHeuristic;
        }
        throw new AssertionError("No value for \"" + intent + "\" (path " + path + ") in the response and no healed path matched either. Body: "
                + truncate(response.asString(), 500));
    }

    private static String healWithClaude(Response response, AiAssistant ai, String path, String intent) {
        String system = """
                You repair JSON path expressions for an API test framework (REST Assured / GPath syntax, e.g. booking.firstname,
                bookingdates.checkin, [0].bookingid). Given the intent of a value, the path that no longer resolves, and the
                actual response body, answer with a single JSON object and nothing else:
                {"path":"<path>","reason":"<one short sentence>"}
                The path must resolve to exactly the value described by the intent.""";
        String user = "Intent: " + intent + "\nBroken path: " + path + "\nResponse body:\n" + truncate(response.asString(), ConfigReader.getInt("ai.body.max.chars"));
        return ai.ask(system, user, 512).map(reply -> {
            try {
                JsonNode json = JSON.readTree(AiAssistant.unfence(reply));
                String candidate = json.path("path").asText();
                String reason = json.path("reason").asText("");
                if (!candidate.isBlank() && tryPath(response, candidate) != null) {
                    record(path, candidate, intent, "claude", reason);
                    return candidate;
                }
                LOG.warn("Claude proposed path {} for \"{}\" but it resolves to nothing", candidate, intent);
            } catch (IOException | RuntimeException e) {
                LOG.warn("Could not use Claude's path proposal: {}", e.toString());
            }
            return null;
        }).orElse(null);
    }

    private static String healWithHeuristics(Response response, String path, String intent) {
        JsonNode root;
        try {
            root = JSON.readTree(response.asString());
        } catch (IOException e) {
            return null;
        }
        List<String> keyPaths = new ArrayList<>();
        collectPaths(root, "", keyPaths);
        for (String variant : intentVariants(intent, path)) {
            // whole path first ("network.name" for "network name"), then the leaf key alone ("bookingid" for "booking id")
            for (String keyPath : keyPaths) {
                if (normalise(keyPath).endsWith(variant) && tryPath(response, keyPath) != null) {
                    record(path, keyPath, intent, "heuristic", "path \"" + keyPath + "\" matches the intent by normalised name");
                    return keyPath;
                }
            }
        }
        return null;
    }

    /** Normalised candidates, most specific first: the whole intent, then progressively shorter tails, then the broken path's leaf. */
    static List<String> intentVariants(String intent, String path) {
        List<String> variants = new ArrayList<>();
        String[] words = intent.toLowerCase(Locale.ROOT).replaceAll("^the\\s+", "").split("[^a-z0-9]+");
        for (int i = 0; i < words.length; i++) {
            String v = String.join("", java.util.Arrays.copyOfRange(words, i, words.length));
            if (!v.isEmpty() && !variants.contains(v)) {
                variants.add(v);
            }
        }
        String leaf = normalise(path.substring(path.lastIndexOf('.') + 1).replaceAll("\\[.*]", ""));
        if (!leaf.isEmpty() && !variants.contains(leaf)) {
            variants.add(leaf);
        }
        return variants;
    }

    private static void collectPaths(JsonNode node, String prefix, List<String> out) {
        if (node.isObject()) {
            for (Iterator<Map.Entry<String, JsonNode>> it = node.fields(); it.hasNext(); ) {
                Map.Entry<String, JsonNode> e = it.next();
                String p = prefix.isEmpty() ? e.getKey() : prefix + "." + e.getKey();
                out.add(p);
                collectPaths(e.getValue(), p, out);
            }
        } else if (node.isArray() && node.size() > 0) {
            collectPaths(node.get(0), prefix.isEmpty() ? "[0]" : prefix + "[0]", out);
        }
    }

    static String normalise(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "...[truncated]" : s;
    }

    private static void record(String original, String healed, String intent, String source, String reason) {
        CACHE.put(original, healed);
        HealEvent event = new HealEvent(intent, original, healed, source, reason);
        EVENTS.get().add(event);
        LOG.info("Healed field path {}", event.describe());
        persist();
    }

    private static synchronized void persist() {
        try {
            Path file = Path.of(ConfigReader.get("ai.heal.cache"));
            Files.createDirectories(file.getParent());
            ObjectNode root = JSON.createObjectNode();
            synchronized (CACHE) {
                CACHE.forEach(root::put);
            }
            Files.writeString(file, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(root));
        } catch (IOException e) {
            LOG.warn("Could not write heal cache: {}", e.toString());
        }
    }
}
