package com.spaceapps.parade.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spaceapps.parade.model.LikelihoodResponse;
import com.spaceapps.parade.service.LikelihoodService;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

public class LikelihoodHandler implements HttpHandler {
    private final ObjectMapper mapper = new ObjectMapper();
    private final LikelihoodService service = new LikelihoodService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
            return;
        }
        try (InputStream is = exchange.getRequestBody()) {
            byte[] bytes = is.readAllBytes();
            String body = new String(bytes, StandardCharsets.UTF_8);
            Map<String, Object> req = mapper.readValue(body, Map.class);
            double lat = ((Number) req.get("latitude")).doubleValue();
            double lon = ((Number) req.get("longitude")).doubleValue();
            String isoDate = (String) req.getOrDefault("isoDate", LocalDate.now().toString());
            String unit = (String) req.getOrDefault("unit", "metric");

            LocalDate date = LocalDate.parse(isoDate);
            ZoneId zone = ZoneId.of((String) req.getOrDefault("timezone", ZoneId.systemDefault().getId()));
            boolean imperial = unit.equalsIgnoreCase("imperial");

            LikelihoodResponse response = service.compute(lat, lon, date, zone, imperial);
            sendJson(exchange, 200, response);
        } catch (Exception e) {
            sendJson(exchange, 400, Map.of("error", e.getMessage()));
        }
    }

    private void sendJson(HttpExchange exchange, int status, Object payload) throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.add("Content-Type", "application/json; charset=utf-8");
        byte[] bytes = mapper.writeValueAsBytes(payload);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
