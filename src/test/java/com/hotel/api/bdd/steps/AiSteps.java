package com.hotel.api.bdd.steps;

import com.hotel.api.ai.AiAssistant;
import com.hotel.api.ai.SelfHealingFields;
import com.hotel.api.bdd.support.ScenarioContext;
import io.cucumber.java.en.Then;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Steps that read response values through <b>legacy paths</b> (field names from an older version of the
 * API contract) so the self-healing layer has to find the current path from the intent.
 */
public class AiSteps {

    private final ScenarioContext ctx;

    public AiSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Then("the {string} read through the legacy path {string} equals {string}")
    public void theValueReadThroughTheLegacyPathEquals(String intent, String legacyPath, String expected) {
        Object value = SelfHealingFields.read(ctx.lastResponse(), legacyPath, intent);
        assertEquals(String.valueOf(value), expected, "Value for \"" + intent + "\"");
    }

    @Then("the {string} read through the legacy path {string} is a positive number")
    public void theValueReadThroughTheLegacyPathIsAPositiveNumber(String intent, String legacyPath) {
        Object value = SelfHealingFields.read(ctx.lastResponse(), legacyPath, intent);
        assertTrue(value instanceof Number && ((Number) value).longValue() > 0, "Value for \"" + intent + "\": " + value);
    }

    @Then("{int} field path(s) was/were healed in this scenario")
    public void fieldPathsWereHealedInThisScenario(int expected) {
        List<SelfHealingFields.HealEvent> events = SelfHealingFields.events();
        assertEquals(events.size(), expected, "Healed paths: " + events);
    }

    @Then("at most {int} field path(s) was/were healed in this scenario")
    public void atMostFieldPathsWereHealedInThisScenario(int max) {
        assertTrue(SelfHealingFields.events().size() <= max, "Healed paths: " + SelfHealingFields.events());
    }

    @Then("the healed path for {string} was decided by Claude or the heuristic")
    public void theHealedPathWasDecidedByClaudeOrTheHeuristic(String intent) {
        SelfHealingFields.HealEvent event = SelfHealingFields.events().stream()
                .filter(e -> e.intent().equals(intent)).findFirst()
                .orElseThrow(() -> new AssertionError("No heal recorded for intent: " + intent));
        assertEquals(event.source(), AiAssistant.get().isOnline() ? "claude" : "heuristic", event.describe());
        assertTrue(!event.healed().equals(event.original()), "Healed path differs from the original");
    }

    @Then("the heal cache holds a replacement for the path {string}")
    public void theHealCacheHoldsAReplacementForThePath(String legacyPath) {
        assertTrue(SelfHealingFields.isHealed(legacyPath), "Cached replacement for " + legacyPath);
    }
}
