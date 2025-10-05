package com.parade.wrisk.model;

public class HourlyPoint {
    private String time; // ISO 8601 local
    private Double temperature;
    private Double apparentTemperature;
    private Double precipMm;
    private Integer precipProbability;
    private Double windSpeed;
    private Double windGusts;
    private Integer humidity;
    private Double dewPoint;
    private Integer riskWet;

    public String getTime() { return time; }
    public void setTime(String time) { this.time = time; }
    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }
    public Double getApparentTemperature() { return apparentTemperature; }
    public void setApparentTemperature(Double apparentTemperature) { this.apparentTemperature = apparentTemperature; }
    public Double getPrecipMm() { return precipMm; }
    public void setPrecipMm(Double precipMm) { this.precipMm = precipMm; }
    public Integer getPrecipProbability() { return precipProbability; }
    public void setPrecipProbability(Integer precipProbability) { this.precipProbability = precipProbability; }
    public Double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(Double windSpeed) { this.windSpeed = windSpeed; }
    public Double getWindGusts() { return windGusts; }
    public void setWindGusts(Double windGusts) { this.windGusts = windGusts; }
    public Integer getHumidity() { return humidity; }
    public void setHumidity(Integer humidity) { this.humidity = humidity; }
    public Double getDewPoint() { return dewPoint; }
    public void setDewPoint(Double dewPoint) { this.dewPoint = dewPoint; }
    public Integer getRiskWet() { return riskWet; }
    public void setRiskWet(Integer riskWet) { this.riskWet = riskWet; }
}
