package com.parade.wrisk.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parade.wrisk.model.GeoResult;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

@Service
public class GeocodingService {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public List<GeoResult> search(String query) {
        try {
            String url = "https://geocoding-api.open-meteo.com/v1/search?name=" +
                    java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8) +
                    "&count=5&language=en&format=json";
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                JsonNode root = mapper.readTree(res.body());
                JsonNode results = root.path("results");
                List<GeoResult> list = new ArrayList<>();
                if (results.isArray()) {
                    for (JsonNode r : results) {
                        String label = r.path("name").asText();
                        String admin1 = r.path("admin1").asText("");
                        String country = r.path("country").asText("");
                        if (!admin1.isEmpty()) label += ", " + admin1;
                        if (!country.isEmpty()) label += ", " + country;
                        double lat = r.path("latitude").asDouble();
                        double lon = r.path("longitude").asDouble();
                        list.add(new GeoResult(label, lat, lon));
                    }
                }
                return list;
            }
        } catch (Exception ignored) {}
        return List.of();
    }
}
