package com.spaceapps.parade.model;

import java.util.Map;

public class LikelihoodResponse {
    public String date;
    public double latitude;
    public double longitude;
    public Map<String, Double> likelihoods; // category -> probability [0..1]
    public Map<String, String> thresholds; // category -> human readable
    public String provider;
    public String timezone;
}
