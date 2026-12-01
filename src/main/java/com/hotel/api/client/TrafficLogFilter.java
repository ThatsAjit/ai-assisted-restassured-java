package com.hotel.api.client;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/** Records every request and response of a scenario so Hooks can attach the transcript to the report. */
public class TrafficLogFilter implements Filter {

    private final StringBuilder log = new StringBuilder();

    @Override
    public Response filter(FilterableRequestSpecification req, FilterableResponseSpecification res, FilterContext ctx) {
        Response response = ctx.next(req, res);
        log.append("> ").append(req.getMethod()).append(' ').append(req.getURI()).append('\n');
        Object body = req.getBody();
        if (body != null) {
            log.append(body).append('\n');
        }
        log.append("< ").append(response.getStatusLine()).append(" (").append(response.getTime()).append(" ms)\n");
        String text = response.asString();
        log.append(text.length() > 2000 ? text.substring(0, 2000) + "...[truncated]" : text).append("\n\n");
        return response;
    }

    public String transcript() {
        return log.toString();
    }
}
