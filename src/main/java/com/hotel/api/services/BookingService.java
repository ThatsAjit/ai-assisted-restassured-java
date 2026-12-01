package com.hotel.api.services;

import com.hotel.api.client.ApiClient;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/** /booking resource: list, read, create, full and partial update, delete. Writes need the token cookie. */
public class BookingService {

    private final ApiClient client;

    public BookingService(ApiClient client) {
        this.client = client;
    }

    public Response ping() {
        return given().spec(client.spec()).get("/ping");
    }

    public Response list(Map<String, String> filters) {
        return given().spec(client.spec()).queryParams(filters).get("/booking");
    }

    public Response get(int id) {
        return given().spec(client.spec()).get("/booking/{id}", id);
    }

    public Response create(Map<String, Object> booking) {
        return given().spec(client.spec()).body(booking).post("/booking");
    }

    public Response update(int id, Map<String, Object> booking, String token) {
        return withToken(token).body(booking).put("/booking/{id}", id);
    }

    public Response patch(int id, Map<String, Object> fields, String token) {
        return withToken(token).body(fields).patch("/booking/{id}", id);
    }

    public Response delete(int id, String token) {
        return withToken(token).delete("/booking/{id}", id);
    }

    private RequestSpecification withToken(String token) {
        RequestSpecification spec = given().spec(client.spec());
        return token == null ? spec : spec.cookie("token", token);
    }
}
