package com.hotel.api.bdd.steps;

import com.hotel.api.bdd.support.ScenarioContext;
import com.hotel.api.config.ConfigReader;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertTrue;

public class AuthSteps {

    private final ScenarioContext ctx;

    public AuthSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    @Given("I have an authentication token")
    public void iHaveAnAuthenticationToken() {
        ctx.token(ctx.auth().token(ConfigReader.get("demo.username"), ConfigReader.get("demo.password")));
    }

    @Given("I have no authentication token")
    public void iHaveNoAuthenticationToken() {
        ctx.token(null);
    }

    @When("I request a token with the demo credentials")
    public void iRequestATokenWithTheDemoCredentials() {
        ctx.lastResponse(ctx.auth().createToken(ConfigReader.get("demo.username"), ConfigReader.get("demo.password")));
    }

    @When("I request a token with username {string} and password {string}")
    public void iRequestATokenWith(String username, String password) {
        ctx.lastResponse(ctx.auth().createToken(username, password));
    }

    @Then("the response contains a non-empty token")
    public void theResponseContainsANonEmptyToken() {
        Response r = ctx.lastResponse();
        String token = r.path("token");
        assertNotNull(token, "No token in " + r.asString());
        assertTrue(token.length() >= 10, "Token too short: " + token);
    }
}
