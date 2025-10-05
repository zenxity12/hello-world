package com.spaceapps.parade.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spaceapps.parade.model.LikelihoodResponse;
import com.spaceapps.parade.service.client.OpenMeteoClient;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

public class LikelihoodService {
    private final OpenMeteoClient client = new OpenMeteoClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LikelihoodResponse compute(double lat, double lon, LocalDate date, ZoneId zoneId, boolean imperial) throws IOException, InterruptedException {
        Map<String, Object> raw = client.fetchDaily(lat, lon, date, zoneId);
        String json = (String) raw.get("raw");
        JsonNode root = objectMapper.readTree(json);

        JsonNode daily = root.path("daily");
        double tmaxC = daily.path("temperature_2m_max").path(0).asDouble(Double.NaN);
        double tminC = daily.path("temperature_2m_min").path(0).asDouble(Double.NaN);
        double precipProb = daily.path("precipitation_probability_max").path(0).asDouble(0);
        double precipSum = daily.path("precipitation_sum").path(0).asDouble(0);
        double gustKmh = daily.path("wind_gusts_10m_max").path(0).asDouble(0);

        double tmax = imperial ? cToF(tmaxC) : tmaxC;
        double tmin = imperial ? cToF(tminC) : tminC;
        double gustMph = gustKmh * 0.621371;

        Map<String, Double> probs = new HashMap<>();
        Map<String, String> thresholds = new HashMap<>();

        // Very hot
        double hotThreshold = imperial ? 95 : 35; // F or C
        double hotProb = sigmoid(tmax - hotThreshold);
        probs.put("very_hot", clamp01(hotProb));
        thresholds.put("very_hot", imperial ? ">= 95°F high" : ">= 35°C high");

        // Very cold
        double coldThreshold = imperial ? 32 : 0; // F or C
        double coldProb = sigmoid(coldThreshold - tmin);
        probs.put("very_cold", clamp01(coldProb));
        thresholds.put("very_cold", imperial ? "<= 32°F low" : "<= 0°C low");

        // Very wet
        double wetProb = clamp01(precipProb / 100.0 + Math.min(1.0, precipSum / (imperial ? 0.5 : 10.0)) * 0.3);
        probs.put("very_wet", wetProb);
        thresholds.put("very_wet", imperial ? ">= 50% precip. prob or >0.5 in" : ">= 50% precip. prob or >10 mm");

        // Very windy
        double windyThreshold = imperial ? 30.0 : 48.3; // ~48.3 km/h is 30 mph
        double windyProb = sigmoid((imperial ? gustMph : gustKmh) - windyThreshold);
        probs.put("very_windy", clamp01(windyProb));
        thresholds.put("very_windy", imperial ? ">= 30 mph gusts" : ">= 50 km/h gusts");

        // Very uncomfortable (heat index proxy using dew point / humidity not available daily; approximate)
        // We use a simple composite: high temp + precip prob + wind extremes increase discomfort
        double discomfort = clamp01(
                0.5 * probs.get("very_hot") +
                        0.2 * probs.get("very_wet") +
                        0.2 * probs.get("very_windy") +
                        0.2 * clamp01((imperial ? (75 - tmin) : (24 - tminC)) / (imperial ? 20.0 : 10.0))
        );
        probs.put("very_uncomfortable", discomfort);
        thresholds.put("very_uncomfortable", "Composite of heat, wetness, wind, chill");

        LikelihoodResponse response = new LikelihoodResponse();
        response.date = date.toString();
        response.latitude = lat;
        response.longitude = lon;
        response.likelihoods = probs;
        response.thresholds = thresholds;
        response.provider = "Open-Meteo";
        response.timezone = zoneId.getId();
        return response;
    }

    private static double cToF(double c) { return c * 9.0 / 5.0 + 32.0; }

    private static double sigmoid(double x) {
        return 1.0 / (1.0 + Math.exp(-x / 3.0));
    }

    private static double clamp01(double v) {
        if (v < 0) return 0; if (v > 1) return 1; return v;
    }
}
