package com.parade.wrisk.model;

import java.util.List;

public class ForecastResponse {
    private String placeLabel;
    private String datetime;
    private String units;
    private double lat;
    private double lon;
    private RiskScores risks;
    private Metrics metrics;
    private List<HourlyPoint> hourly;
    private List<Suggestion> suggestions;

    public static class Metrics {
        public Double temperature;
        public Double apparentTemperature;
        public Double precipMmHr;
        public Integer precipProbability;
        public Double windSpeed;
        public Double windGust;
        public Integer humidity;
        public Double dewPoint;
    }

    public String getPlaceLabel() { return placeLabel; }
    public void setPlaceLabel(String placeLabel) { this.placeLabel = placeLabel; }
    public String getDatetime() { return datetime; }
    public void setDatetime(String datetime) { this.datetime = datetime; }
    public String getUnits() { return units; }
    public void setUnits(String units) { this.units = units; }
    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }
    public double getLon() { return lon; }
    public void setLon(double lon) { this.lon = lon; }
    public RiskScores getRisks() { return risks; }
    public void setRisks(RiskScores risks) { this.risks = risks; }
    public Metrics getMetrics() { return metrics; }
    public void setMetrics(Metrics metrics) { this.metrics = metrics; }
    public List<HourlyPoint> getHourly() { return hourly; }
    public void setHourly(List<HourlyPoint> hourly) { this.hourly = hourly; }
    public List<Suggestion> getSuggestions() { return suggestions; }
    public void setSuggestions(List<Suggestion> suggestions) { this.suggestions = suggestions; }
}
