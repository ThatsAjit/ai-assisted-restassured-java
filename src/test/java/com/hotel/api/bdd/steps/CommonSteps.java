package com.hotel.api.bdd.steps;

import com.hotel.api.bdd.support.ScenarioContext;
import io.cucumber.java.en.Then;
import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

/** Assertions on the last response that every feature shares: status, fields, schema, timing. */
public class CommonSteps {

    private final ScenarioContext ctx;

    public CommonSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Then("the response status is {int}")
    public void theResponseStatusIs(int status) {
        Response r = ctx.lastResponse();
        assertEquals(r.statusCode(), status, "Status for " + r.statusLine() + " body: " + r.asString());
    }

    @Then("the response body is {string}")
    public void theResponseBodyIs(String text) {
        assertEquals(ctx.lastResponse().asString().trim(), text);
    }

    @Then("the response contains the fields:")
    public void theResponseContainsTheFields(Map<String, String> expected) {
        Response r = ctx.lastResponse();
        for (Map.Entry<String, String> e : expected.entrySet()) {
            Object actual = r.path(e.getKey());
            assertNotNull(actual, "Field " + e.getKey() + " missing in " + r.asString());
            assertEquals(String.valueOf(actual), e.getValue(), "Field " + e.getKey());
        }
    }

    @Then("the response has the fields:")
    public void theResponseHasTheFields(List<String> fields) {
        Response r = ctx.lastResponse();
        for (String f : fields) {
            assertNotNull(r.path(f), "Field " + f + " missing in " + r.asString());
        }
    }

    @Then("the response matches the schema {string}")
    public void theResponseMatchesTheSchema(String schemaFile) {
        ctx.lastResponse().then().body(JsonSchemaValidator.matchesJsonSchemaInClasspath("schemas/" + schemaFile));
    }

    @Then("the response content type is JSON")
    public void theResponseContentTypeIsJson() {
        String type = ctx.lastResponse().contentType();
        assertTrue(type != null && type.contains("json"), "Content type was " + type);
    }

    @Then("the response arrives within {int} seconds")
    public void theResponseArrivesWithinSeconds(int seconds) {
        long ms = ctx.lastResponse().time();
        assertTrue(ms <= seconds * 1000L, "Response took " + ms + " ms");
    }
}
