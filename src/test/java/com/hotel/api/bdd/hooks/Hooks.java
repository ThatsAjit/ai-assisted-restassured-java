package com.hotel.api.bdd.hooks;

import com.hotel.api.bdd.support.ScenarioContext;
import com.hotel.api.config.ConfigReader;
import io.cucumber.java.After;
import io.cucumber.java.Scenario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Attaches the HTTP transcript to every scenario and removes bookings the scenario created. */
public class Hooks {

    private static final Logger log = LoggerFactory.getLogger(Hooks.class);
    private final ScenarioContext ctx;

    public Hooks(ScenarioContext ctx) {
        this.ctx = ctx;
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
    public void attachTraffic(Scenario scenario) {
        String transcript = ctx.traffic().transcript();
        if (!transcript.isEmpty()) {
            scenario.attach(transcript, "text/plain", "http-transcript");
        }
    }
}
