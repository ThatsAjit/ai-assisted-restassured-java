package com.hotel.api.bdd.hooks;

import com.hotel.api.ai.AiAssistant;
import com.hotel.api.ai.FailureTriage;
import com.hotel.api.ai.SelfHealingFields;
import com.hotel.api.bdd.support.ScenarioContext;
import com.hotel.api.config.ConfigReader;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Attaches the HTTP transcript, the self-healing log and (on failure) the AI triage to every scenario,
 * and removes bookings the scenario created.
 */
public class Hooks {

    private static final Logger log = LoggerFactory.getLogger(Hooks.class);
    private final ScenarioContext ctx;

    public Hooks(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Before
    public void resetAi() {
        SelfHealingFields.reset();
    }

    @After(order = 10)
    public void cleanUpBooking(Scenario scenario) {
        if (!ctx.hasBooking()) {
            return;
        }
        try {
            String token = ctx.token() != null
                    ? ctx.token()
                    : ctx.auth().token(ConfigReader.get("demo.username"), ConfigReader.get("demo.password"));
            int status = ctx.bookings().delete(ctx.bookingId(), token).statusCode();
            log.info("Cleanup: deleted booking {} -> HTTP {}", ctx.bookingId(), status);
        } catch (RuntimeException e) {
            log.warn("Cleanup of booking {} failed: {}", ctx.bookingId(), e.getMessage());
        }
    }

    @After(order = 0)
    public void attachReports(Scenario scenario) {
        String transcript = ctx.traffic().transcript();
        if (!transcript.isEmpty()) {
            scenario.attach(transcript, "text/plain", "http-transcript");
        }
        if (!SelfHealingFields.events().isEmpty()) {
            StringBuilder healLog = new StringBuilder("Self-healed response field paths in this scenario:\n");
            SelfHealingFields.events().forEach(e -> healLog.append("- ").append(e.describe()).append('\n'));
            scenario.attach(healLog.toString(), "text/plain", "Self-healing log");
        }
        if (scenario.isFailed()) {
            String error = scenario.getStatus() + " in \"" + scenario.getName() + "\"";
            scenario.attach(FailureTriage.diagnose(scenario.getName(), error, transcript), "text/markdown", "Failure triage");
        }
        scenario.log(AiAssistant.get().usageSummary());
    }
}
