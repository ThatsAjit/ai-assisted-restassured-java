package com.hotel.api.bdd.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

/**
 * Cucumber entry point, executed by TestNG through Surefire.
 * Filter scenarios with -Dcucumber.filter.tags="@booking".
 */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = {"com.hotel.api.bdd.hooks", "com.hotel.api.bdd.steps"},
        plugin = {
                "pretty",
                "summary",
                "html:target/cucumber-reports/cucumber.html",
                "json:target/cucumber-reports/cucumber.json"
        },
        monochrome = true)
public class TestRunner extends AbstractTestNGCucumberTests {

    /** Scenarios are independent (each creates its own booking), so they can run in parallel. */
    @Override
    @DataProvider(parallel = false)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
