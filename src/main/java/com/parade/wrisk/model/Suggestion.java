package com.parade.wrisk.model;

public class Suggestion {
    private String date; // YYYY-MM-DD
    private int overall;
    private int veryWet;
    private int veryUncomfortable;

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public int getOverall() { return overall; }
    public void setOverall(int overall) { this.overall = overall; }
    public int getVeryWet() { return veryWet; }
    public void setVeryWet(int veryWet) { this.veryWet = veryWet; }
    public int getVeryUncomfortable() { return veryUncomfortable; }
    public void setVeryUncomfortable(int veryUncomfortable) { this.veryUncomfortable = veryUncomfortable; }
}
