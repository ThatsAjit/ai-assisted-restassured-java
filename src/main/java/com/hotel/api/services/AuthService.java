package com.hotel.api.services;

import com.hotel.api.client.ApiClient;
import io.restassured.response.Response;

import java.util.Map;

import static io.restassured.RestAssured.given;

/** POST /auth: returns a token used as a cookie for PUT, PATCH and DELETE. */
public class AuthService {

    private final ApiClient client;

    public AuthService(ApiClient client) {
        this.client = client;
    }

    public Response createToken(String username, String password) {
        return given().spec(client.spec())
                .body(Map.of("username", username, "password", password))
                .post("/auth");
    }

    public String token(String username, String password) {
        return createToken(username, password).then().statusCode(200).extract().path("token");
    }
}
