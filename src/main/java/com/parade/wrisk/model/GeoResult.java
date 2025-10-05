package com.parade.wrisk.model;

public class GeoResult {
    private String label;
    private double lat;
    private double lon;

    public GeoResult() {}

    public GeoResult(String label, double lat, double lon) {
        this.label = label;
        this.lat = lat;
        this.lon = lon;
    }

    public String getLabel() { return label; }
    public double getLat() { return lat; }
    public double getLon() { return lon; }

    public void setLabel(String label) { this.label = label; }
    public void setLat(double lat) { this.lat = lat; }
    public void setLon(double lon) { this.lon = lon; }
}
