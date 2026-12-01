package com.hotel.api.bdd.steps;

import com.hotel.api.bdd.support.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

public class BookingSteps {

    private final ScenarioContext ctx;

    public BookingSteps(ScenarioContext ctx) {
        this.ctx = ctx;
    }

    /** Builds the API payload from a flat table: firstname, lastname, totalprice, depositpaid, checkin, checkout, additionalneeds. */
    private static Map<String, Object> toPayload(Map<String, String> row) {
        Map<String, Object> booking = new LinkedHashMap<>();
        booking.put("firstname", row.get("firstname"));
        booking.put("lastname", row.get("lastname"));
        booking.put("totalprice", Integer.parseInt(row.get("totalprice")));
        booking.put("depositpaid", Boolean.parseBoolean(row.get("depositpaid")));
        booking.put("bookingdates", Map.of("checkin", row.get("checkin"), "checkout", row.get("checkout")));
        if (row.get("additionalneeds") != null) {
            booking.put("additionalneeds", row.get("additionalneeds"));
        }
        return booking;
    }

    /** A last name unique to this run so list filters find only our booking on the shared demo. */
    private static String unique(String value) {
        return value.replace("{unique}", "Run" + Long.toString(System.nanoTime(), 36));
    }

    @Given("a booking exists with:")
    public void aBookingExistsWith(Map<String, String> row) {
        Map<String, String> data = new HashMap<>(row);
        data.replaceAll((k, v) -> unique(v));
        Map<String, Object> payload = toPayload(data);
        Response r = ctx.bookings().create(payload);
        assertEquals(r.statusCode(), 200, "Could not create booking: " + r.asString());
        ctx.bookingPayload(payload);
        ctx.bookingId(r.path("bookingid"));
        ctx.lastResponse(r);
    }

    @When("I check the API health endpoint")
    public void iCheckTheApiHealthEndpoint() {
        ctx.lastResponse(ctx.bookings().ping());
    }

    @When("I create a booking with:")
    public void iCreateABookingWith(Map<String, String> row) {
        Map<String, String> data = new HashMap<>(row);
        data.replaceAll((k, v) -> unique(v));
        Map<String, Object> payload = toPayload(data);
        ctx.bookingPayload(payload);
        Response r = ctx.bookings().create(payload);
        ctx.lastResponse(r);
        if (r.statusCode() == 200 && r.path("bookingid") != null) {
            ctx.bookingId(r.path("bookingid"));
        }
    }

    @When("I create a booking with only:")
    public void iCreateABookingWithOnly(Map<String, String> fields) {
        Map<String, Object> payload = new LinkedHashMap<>(fields);
        ctx.lastResponse(ctx.bookings().create(payload));
    }

    @When("I fetch that booking")
    public void iFetchThatBooking() {
        ctx.lastResponse(ctx.bookings().get(ctx.bookingId()));
    }

    @When("I fetch booking {int}")
    public void iFetchBooking(int id) {
        ctx.lastResponse(ctx.bookings().get(id));
    }

    @When("I list all bookings")
    public void iListAllBookings() {
        ctx.lastResponse(ctx.bookings().list(Map.of()));
    }

    @When("I list bookings filtered by that booking's last name")
    public void iListBookingsFilteredByLastName() {
        String lastname = (String) ctx.bookingPayload().get("lastname");
        ctx.lastResponse(ctx.bookings().list(Map.of("lastname", lastname)));
    }

    @When("I update that booking with:")
    public void iUpdateThatBookingWith(Map<String, String> row) {
        Map<String, Object> payload = toPayload(row);
        ctx.bookingPayload(payload);
        ctx.lastResponse(ctx.bookings().update(ctx.bookingId(), payload, ctx.token()));
    }

    @When("I partially update that booking with:")
    public void iPartiallyUpdateThatBookingWith(Map<String, String> fields) {
        Map<String, Object> patch = new LinkedHashMap<>();
        fields.forEach((k, v) -> patch.put(k, k.equals("totalprice") ? Integer.parseInt(v) : v));
        ctx.lastResponse(ctx.bookings().patch(ctx.bookingId(), patch, ctx.token()));
    }

    @When("I delete that booking")
    public void iDeleteThatBooking() {
        ctx.lastResponse(ctx.bookings().delete(ctx.bookingId(), ctx.token()));
    }

    @Then("the response contains a booking id")
    public void theResponseContainsABookingId() {
        Integer id = ctx.lastResponse().path("bookingid");
        assertTrue(id != null && id > 0, "No bookingid in " + ctx.lastResponse().asString());
    }

    @Then("the returned booking matches what was sent")
    public void theReturnedBookingMatchesWhatWasSent() {
        Response r = ctx.lastResponse();
        Map<String, Object> actual = r.path("booking") != null ? r.path("booking") : r.path("$");
        Map<String, Object> expected = ctx.bookingPayload();
        for (String key : List.of("firstname", "lastname", "totalprice", "depositpaid")) {
            assertEquals(String.valueOf(actual.get(key)), String.valueOf(expected.get(key)), "Field " + key);
        }
        assertEquals(actual.get("bookingdates"), expected.get("bookingdates"), "bookingdates");
    }

    @Then("the booking list contains that booking")
    public void theBookingListContainsThatBooking() {
        List<Integer> ids = ctx.lastResponse().path("bookingid");
        assertTrue(ids.contains(ctx.bookingId()), "Booking " + ctx.bookingId() + " not in list of " + ids.size());
    }

    @Then("the booking list contains only that booking")
    public void theBookingListContainsOnlyThatBooking() {
        List<Integer> ids = ctx.lastResponse().path("bookingid");
        assertEquals(ids, List.of(ctx.bookingId()), "Filtered list");
    }

    @Then("the booking list is not empty")
    public void theBookingListIsNotEmpty() {
        List<Integer> ids = ctx.lastResponse().path("bookingid");
        assertFalse(ids.isEmpty(), "Booking list is empty");
    }

    @Then("fetching that booking returns {int}")
    public void fetchingThatBookingReturns(int status) {
        assertEquals(ctx.bookings().get(ctx.bookingId()).statusCode(), status);
    }
}
