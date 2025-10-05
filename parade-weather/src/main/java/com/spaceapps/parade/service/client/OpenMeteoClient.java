package com.spaceapps.parade.service.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class OpenMeteoClient {
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public Map<String, Object> fetchDaily(double lat, double lon, LocalDate date, ZoneId zoneId) throws IOException, InterruptedException {
        String start = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String url = String.format(
                "https://api.open-meteo.com/v1/forecast?latitude=%f&longitude=%f&hourly=temperature_2m,relative_humidity_2m,precipitation_probability,precipitation,apparent_temperature,wind_speed_10m,wind_gusts_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,wind_gusts_10m_max&start_date=%s&end_date=%s&timezone=%s",
                lat, lon, start, start, zoneId.getId()
        );
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<byte[]> resp = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() != 200) {
            throw new IOException("Open-Meteo error: " + resp.statusCode());
        }
        String json = new String(resp.body(), StandardCharsets.UTF_8);
        Map<String, Object> result = new HashMap<>();
        result.put("raw", json);
        return result;
    }
}
