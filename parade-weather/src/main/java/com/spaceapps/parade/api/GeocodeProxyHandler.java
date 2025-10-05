package com.spaceapps.parade.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeocodeProxyHandler implements HttpHandler {
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equalsIgnoreCase("GET")) {
            sendJson(exchange, 405, Map.of("error", "Method not allowed"));
            return;
        }
        String q = queryParam(exchange.getRequestURI(), "q");
        if (q == null || q.isBlank()) {
            sendJson(exchange, 400, Map.of("error", "Missing q"));
            return;
        }
        String url = "https://nominatim.openstreetmap.org/search?format=json&q=" + URLEncoder.encode(q, StandardCharsets.UTF_8);
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .header("User-Agent", "ParadeWeather/1.0 (spaceapps)")
                    .GET().build();
            HttpResponse<byte[]> resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() != 200) {
                sendJson(exchange, 502, Map.of("error", "Geocoding failed"));
                return;
            }
            JsonNode root = mapper.readTree(resp.body());
            List<Map<String, Object>> out = new ArrayList<>();
            for (JsonNode n : root) {
                Map<String, Object> item = new HashMap<>();
                item.put("displayName", n.path("display_name").asText());
                item.put("lat", n.path("lat").asDouble());
                item.put("lon", n.path("lon").asDouble());
                out.add(item);
            }
            sendJson(exchange, 200, Map.of("results", out));
        } catch (Exception e) {
            sendJson(exchange, 500, Map.of("error", e.getMessage()));
        }
    }

    private String queryParam(URI uri, String key) {
        String q = uri.getRawQuery();
        if (q == null) return null;
        for (String part : q.split("&")) {
            int i = part.indexOf('=');
            if (i > 0 && part.substring(0, i).equals(key)) {
                return java.net.URLDecoder.decode(part.substring(i + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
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
