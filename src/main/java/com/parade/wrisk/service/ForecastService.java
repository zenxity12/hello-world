package com.parade.wrisk.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.parade.wrisk.model.*;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ForecastService {
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public ForecastResponse forecast(ForecastRequest req) {
        try {
            String units = req.getUnits();
            boolean imperial = "imperial".equalsIgnoreCase(units);
            String params = String.join("",
                    "&hourly=temperature_2m,apparent_temperature,precipitation,precipitation_probability,",
                    "wind_speed_10m,wind_gusts_10m,relative_humidity_2m,dew_point_2m",
                    "&daily=precipitation_sum,precipitation_probability_max,temperature_2m_max,temperature_2m_min,",
                    "apparent_temperature_max,apparent_temperature_min,wind_speed_10m_max",
                    "&timezone=auto&forecast_days=16",
                    imperial ? "&temperature_unit=fahrenheit&windspeed_unit=mph&precipitation_unit=inch" :
                            "&temperature_unit=celsius&windspeed_unit=kmh&precipitation_unit=mm"
            );
            String url = String.format(Locale.ROOT,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f%s",
                    req.getLatitude(), req.getLongitude(), params);

            HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(url)).GET().build();
            HttpResponse<String> res = http.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() < 200 || res.statusCode() >= 300) {
                throw new RuntimeException("Forecast API failed: " + res.statusCode());
            }
            JsonNode root = mapper.readTree(res.body());
            JsonNode hourly = root.path("hourly");
            JsonNode timeArr = hourly.path("time");
            List<String> times = new ArrayList<>();
            for (JsonNode t : timeArr) times.add(t.asText());

            String targetTs = req.getDate() + "T" + req.getTime();
            int idx = indexOfClosest(times, targetTs);

            double temp = getDouble(hourly, "temperature_2m", idx);
            double appTemp = getDouble(hourly, "apparent_temperature", idx);
            double precip = getDouble(hourly, "precipitation", idx);
            int precipProb = (int)Math.round(getDouble(hourly, "precipitation_probability", idx));
            double wind = getDouble(hourly, "wind_speed_10m", idx);
            double gust = getDouble(hourly, "wind_gusts_10m", idx);
            int rh = (int)Math.round(getDouble(hourly, "relative_humidity_2m", idx));
            double dew = getDouble(hourly, "dew_point_2m", idx);

            // Build 6-hour window around event
            List<HourlyPoint> window = new ArrayList<>();
            for (int k = Math.max(0, idx-3); k <= Math.min(times.size()-1, idx+3); k++) {
                HourlyPoint hp = new HourlyPoint();
                hp.setTime(times.get(k));
                hp.setTemperature(getDouble(hourly, "temperature_2m", k));
                hp.setApparentTemperature(getDouble(hourly, "apparent_temperature", k));
                hp.setPrecipMm(getDouble(hourly, "precipitation", k));
                hp.setPrecipProbability((int)Math.round(getDouble(hourly, "precipitation_probability", k)));
                hp.setWindSpeed(getDouble(hourly, "wind_speed_10m", k));
                hp.setWindGusts(getDouble(hourly, "wind_gusts_10m", k));
                hp.setHumidity((int)Math.round(getDouble(hourly, "relative_humidity_2m", k)));
                hp.setDewPoint(getDouble(hourly, "dew_point_2m", k));
                hp.setRiskWet(scoreWet(hp.getPrecipProbability(), hp.getPrecipMm()));
                window.add(hp);
            }

            RiskScores scores = new RiskScores();
            scores.setVeryWet(scoreWet(precipProb, precip));
            scores.setVeryWindy(scoreWind(Math.max(wind, gust), imperial));
            scores.setVeryHot(scoreHot(appTemp, imperial));
            scores.setVeryCold(scoreCold(appTemp, imperial));
            scores.setVeryUncomfortable(scoreUncomfortable(appTemp, dew, Math.max(wind, gust), imperial));
            int overall = (int)Math.round(
                    0.35 * scores.getVeryWet() +
                    0.25 * scores.getVeryUncomfortable() +
                    0.20 * scores.getVeryWindy() +
                    0.10 * scores.getVeryHot() +
                    0.10 * scores.getVeryCold());
            scores.setOverall(Math.min(100, Math.max(0, overall)));

            // Suggestions: scan next 10 days at mid-day 12:00
            List<Suggestion> suggestions = suggestDates(root, req, imperial);

            ForecastResponse out = new ForecastResponse();
            out.setPlaceLabel(null); // frontend may pass label separately later
            out.setDatetime(targetTs);
            out.setUnits(units);
            out.setLat(req.getLatitude());
            out.setLon(req.getLongitude());
            out.setRisks(scores);
            ForecastResponse.Metrics m = new ForecastResponse.Metrics();
            m.temperature = round(temp);
            m.apparentTemperature = round(appTemp);
            m.precipMmHr = round(precip);
            m.precipProbability = precipProb;
            m.windSpeed = round(wind);
            m.windGust = round(gust);
            m.humidity = rh;
            m.dewPoint = round(dew);
            out.setMetrics(m);
            out.setHourly(window);
            out.setSuggestions(suggestions);
            return out;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static int indexOfClosest(List<String> times, String target) {
        int exact = times.indexOf(target);
        if (exact >= 0) return exact;
        // fallback: closest by diff in hours
        long minDiff = Long.MAX_VALUE; int best = 0;
        for (int i = 0; i < times.size(); i++) {
            long diff = Math.abs(parse(times.get(i)).until(parse(target), java.time.temporal.ChronoUnit.HOURS));
            if (diff < minDiff) { minDiff = diff; best = i; }
        }
        return best;
    }

    private static LocalDateTime parse(String ts) {
        return LocalDateTime.parse(ts);
    }

    private static double getDouble(JsonNode parent, String key, int idx) {
        JsonNode arr = parent.path(key);
        if (arr.isArray() && idx >= 0 && idx < arr.size()) {
            return arr.get(idx).asDouble();
        }
        return Double.NaN;
    }

    private static double round(double v) { return Math.round(v * 10.0) / 10.0; }

    private static int clamp0_100(double v) { return (int)Math.max(0, Math.min(100, Math.round(v))); }

    private static int scoreWet(int probability, double rate) {
        // rate is mm/h (or inch/h if imperial but relative scaling similar)
        double rScaled = scalePiecewise(rate,
                new double[]{0, 0.2, 1, 2.5, 5},
                new double[]{0, 10, 40, 75, 100});
        double score = 0.7 * probability + 0.3 * rScaled;
        return clamp0_100(score);
    }

    private static int scoreWind(double speed, boolean imperial) {
        // speed: km/h or mph depending on units
        double[] x = imperial ? new double[]{5, 10, 20, 30, 40, 50, 60} : new double[]{10, 20, 30, 45, 60, 80, 100};
        double[] y = new double[]{5, 10, 25, 45, 65, 85, 100};
        return clamp0_100(scalePiecewise(speed, x, y));
    }

    private static int scoreHot(double apparent, boolean imperial) {
        double a = apparent;
        if (imperial) {
            // convert to °C for thresholds
            a = (a - 32.0) * 5.0 / 9.0;
        }
        double score = scalePiecewise(a,
                new double[]{24, 27, 30, 32, 35, 38, 42},
                new double[]{10, 25, 45, 65, 85, 95, 100});
        return clamp0_100(score);
    }

    private static int scoreCold(double apparent, boolean imperial) {
        double a = apparent;
        if (imperial) {
            a = (a - 32.0) * 5.0 / 9.0;
        }
        // Invert scale: colder -> higher risk
        double score = scalePiecewise(a,
                new double[]{5, 0, -5, -10, -15, -25},
                new double[]{10, 25, 45, 70, 90, 100});
        return clamp0_100(score);
    }

    private static int scoreUncomfortable(double apparent, double dewPoint, double wind, boolean imperial) {
        double atC = apparent;
        double dpC = dewPoint;
        double windLocal = wind;
        if (imperial) {
            atC = (apparent - 32.0) * 5.0 / 9.0;
            dpC = (dewPoint - 32.0) * 5.0 / 9.0;
            windLocal = wind * 1.60934; // mph -> km/h for penalty scale
        }
        // temp comfort band 18-26°C
        double tempDiff = 0.0;
        if (atC < 18) tempDiff = 18 - atC; else if (atC > 26) tempDiff = atC - 26;
        double tempDiscomfort = scalePiecewise(tempDiff, new double[]{0, 2, 4, 8, 12, 16}, new double[]{0, 10, 30, 60, 85, 100});
        double mugginess = scalePiecewise(dpC, new double[]{12, 16, 18, 21, 24, 26}, new double[]{0, 10, 25, 55, 85, 100});
        double windPenalty = scalePiecewise(windLocal, new double[]{15, 30, 45, 60, 80}, new double[]{0, 10, 25, 40, 60});
        double score = 0.6 * tempDiscomfort + 0.3 * mugginess + 0.1 * windPenalty;
        return clamp0_100(score);
    }

    private static double scalePiecewise(double x, double[] xp, double[] fp) {
        if (Double.isNaN(x)) return 0.0;
        if (x <= xp[0]) return fp[0];
        for (int i = 1; i < xp.length; i++) {
            if (x <= xp[i]) {
                double t = (x - xp[i-1]) / (xp[i] - xp[i-1]);
                return fp[i-1] + t * (fp[i] - fp[i-1]);
            }
        }
        return fp[fp.length-1];
    }

    private List<Suggestion> suggestDates(JsonNode root, ForecastRequest req, boolean imperial) {
        JsonNode daily = root.path("daily");
        List<String> days = new ArrayList<>();
        for (JsonNode t : daily.path("time")) days.add(t.asText());
        JsonNode dailyPrecipSum = daily.path("precipitation_sum");
        JsonNode dailyPrecipProb = daily.path("precipitation_probability_max");
        JsonNode dailyAppMax = daily.path("apparent_temperature_max");
        JsonNode dailyAppMin = daily.path("apparent_temperature_min");
        JsonNode dailyWindMax = daily.path("wind_speed_10m_max");

        List<Suggestion> all = new ArrayList<>();
        for (int i = 0; i < days.size(); i++) {
            String day = days.get(i);
            // approximate midday risk using daily aggregates
            double appMid = (dailyAppMax.get(i).asDouble() + dailyAppMin.get(i).asDouble()) / 2.0;
            int p = dailyPrecipProb.get(i).asInt();
            double r = dailyPrecipSum.get(i).asDouble();
            double w = dailyWindMax.get(i).asDouble();
            int wet = scoreWet(p, r);
            int uncomfort = scoreUncomfortable(appMid, appMid, w, imperial); // missing daily dew, use temp proxy
            int windy = scoreWind(w, imperial);
            int hot = scoreHot(appMid, imperial);
            int cold = scoreCold(appMid, imperial);
            int overall = (int)Math.round(0.35*wet + 0.25*uncomfort + 0.20*windy + 0.10*hot + 0.10*cold);
            Suggestion s = new Suggestion();
            s.setDate(day);
            s.setVeryWet(wet);
            s.setVeryUncomfortable(uncomfort);
            s.setOverall(Math.min(100, Math.max(0, overall)));
            all.add(s);
        }
        // Prefer dates within next 10 days different from requested
        LocalDate requested = LocalDate.parse(req.getDate());
        List<Suggestion> filtered = all.stream()
                .filter(s -> !LocalDate.parse(s.getDate()).equals(requested))
                .sorted(Comparator.comparingInt(Suggestion::getOverall))
                .limit(5)
                .collect(Collectors.toList());
        return filtered;
    }
}
