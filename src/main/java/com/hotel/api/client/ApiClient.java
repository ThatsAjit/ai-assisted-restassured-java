package com.hotel.api.client;

import com.hotel.api.config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Builds request specifications with the base URL, JSON defaults, timeouts and the per-scenario log filter.
 * Accept is a single media type on purpose: Restful Booker answers 418 to REST Assured's default Accept list.
 */
public final class ApiClient {

    private final Filter logFilter;

    public ApiClient(Filter logFilter) {
        this.logFilter = logFilter;
    }

    public RequestSpecification spec() {
        int timeoutMs = ConfigReader.timeoutSeconds() * 1000;
        RestAssuredConfig config = RestAssured.config().httpClient(HttpClientConfig.httpClientConfig()
                .setParam("http.connection.timeout", timeoutMs)
                .setParam("http.socket.timeout", timeoutMs));
        return new RequestSpecBuilder()
                .setBaseUri(ConfigReader.baseUrl())
                .setContentType(ContentType.JSON)
                .addHeader("Accept", "application/json")
                .setConfig(config)
                .addFilter(logFilter)
                .build();
    }
}
