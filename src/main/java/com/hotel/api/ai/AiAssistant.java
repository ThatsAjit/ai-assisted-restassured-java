package com.hotel.api.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.hotel.api.config.ConfigReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Optional;

/**
 * Thin wrapper around the Anthropic Java SDK used by every AI feature of the framework.
 *
 * <p>The assistant is <b>enabled</b> only when {@code ai.enabled=true} and an {@code ANTHROPIC_API_KEY}
 * is present in the environment. Otherwise it is <b>offline</b> and every caller falls back to a
 * deterministic, non-AI behaviour, so the suite still runs (and passes) on a machine or CI runner
 * without a key.
 */
public final class AiAssistant {

    private static final Logger LOG = LoggerFactory.getLogger(AiAssistant.class);
    private static volatile AiAssistant instance;

    private final AnthropicClient client;
    private final String model;
    private final OutputConfig.Effort effort;
    private long inputTokens;
    private long outputTokens;
    private int calls;

    private AiAssistant(AnthropicClient client) {
        this.client = client;
        this.model = ConfigReader.get("ai.model");
        this.effort = effortFromConfig();
    }

    public static AiAssistant get() {
        if (instance == null) {
            synchronized (AiAssistant.class) {
                if (instance == null) {
                    instance = create();
                }
            }
        }
        return instance;
    }

    private static AiAssistant create() {
        boolean enabled = ConfigReader.getBoolean("ai.enabled");
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (!enabled || key == null || key.isBlank()) {
            LOG.info("AI assistance is OFFLINE (ai.enabled={}, ANTHROPIC_API_KEY {}). Falling back to heuristics.",
                    enabled, key == null || key.isBlank() ? "missing" : "present");
            return new AiAssistant(null);
        }
        LOG.info("AI assistance is ONLINE with model {}", ConfigReader.get("ai.model"));
        return new AiAssistant(AnthropicOkHttpClient.fromEnv());
    }

    /** True when requests will actually reach Claude. */
    public boolean isOnline() {
        return client != null;
    }

    /**
     * Sends one system + user prompt and returns the text of the reply, or empty when offline or on
     * any API error (callers always have a non-AI fallback, so the suite never fails because of the AI).
     */
    public synchronized Optional<String> ask(String system, String user, long maxTokens) {
        if (!isOnline()) {
            return Optional.empty();
        }
        try {
            MessageCreateParams params = MessageCreateParams.builder()
                    .model(model)
                    .maxTokens(maxTokens)
                    .system(system)
                    .outputConfig(OutputConfig.builder().effort(effort).build())
                    .addUserMessage(user)
                    .build();
            Message response = client.messages().create(params);
            calls++;
            inputTokens += response.usage().inputTokens();
            outputTokens += response.usage().outputTokens();
            StringBuilder text = new StringBuilder();
            response.content().forEach(block -> block.text().ifPresent(t -> text.append(t.text())));
            LOG.debug("Claude reply ({} in / {} out tokens): {}", response.usage().inputTokens(),
                    response.usage().outputTokens(), text);
            return Optional.of(text.toString().trim());
        } catch (RuntimeException e) {
            LOG.warn("Claude request failed, using fallback: {}", e.toString());
            return Optional.empty();
        }
    }

    /** One-line usage summary for the report. */
    public String usageSummary() {
        if (!isOnline()) {
            return "AI offline (no ANTHROPIC_API_KEY): heuristic fallbacks were used.";
        }
        return String.format("Claude %s: %d call(s), %d input / %d output tokens", model, calls, inputTokens, outputTokens);
    }

    private static OutputConfig.Effort effortFromConfig() {
        String value = ConfigReader.get("ai.effort").toUpperCase(Locale.ROOT);
        return switch (value) {
            case "MEDIUM" -> OutputConfig.Effort.MEDIUM;
            case "HIGH" -> OutputConfig.Effort.HIGH;
            case "XHIGH" -> OutputConfig.Effort.XHIGH;
            case "MAX" -> OutputConfig.Effort.MAX;
            default -> OutputConfig.Effort.LOW;
        };
    }

    /** Strips a Markdown code fence if the model wrapped its answer in one. */
    static String unfence(String text) {
        String t = text.trim();
        if (t.startsWith("```")) {
            int firstNewline = t.indexOf('\n');
            t = firstNewline > 0 ? t.substring(firstNewline + 1) : t.substring(3);
            if (t.endsWith("```")) {
                t = t.substring(0, t.length() - 3);
            }
        }
        return t.trim();
    }
}
