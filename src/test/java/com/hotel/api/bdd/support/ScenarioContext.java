package com.hotel.api.bdd.support;

import com.hotel.api.client.ApiClient;
import com.hotel.api.client.TrafficLogFilter;
import com.hotel.api.services.AuthService;
import com.hotel.api.services.BookingService;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.Map;

/** Per-scenario state injected into step classes by PicoContainer: services, the last response, ids and the token. */
public class ScenarioContext {

    private final TrafficLogFilter traffic = new TrafficLogFilter();
    private final ApiClient client = new ApiClient(traffic);
    private final AuthService auth = new AuthService(client);
    private final BookingService bookings = new BookingService(client);

    private Response lastResponse;
    private String token;
    private Integer bookingId;
    private Map<String, Object> bookingPayload = new HashMap<>();

    public TrafficLogFilter traffic() {
        return traffic;
    }

    public AuthService auth() {
        return auth;
    }

    public BookingService bookings() {
        return bookings;
    }

    public Response lastResponse() {
        if (lastResponse == null) {
            throw new IllegalStateException("No request has been sent yet in this scenario");
        }
        return lastResponse;
    }

    public void lastResponse(Response response) {
        this.lastResponse = response;
    }

    public String token() {
        return token;
    }

    public void token(String token) {
        this.token = token;
    }

    public int bookingId() {
        if (bookingId == null) {
            throw new IllegalStateException("No booking has been created in this scenario");
        }
        return bookingId;
    }

    public void bookingId(int id) {
        this.bookingId = id;
    }

    public boolean hasBooking() {
        return bookingId != null;
    }

    public Map<String, Object> bookingPayload() {
        return bookingPayload;
    }

    public void bookingPayload(Map<String, Object> payload) {
        this.bookingPayload = payload;
    }
}
