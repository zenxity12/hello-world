package com.parade.wrisk.controller;

import com.parade.wrisk.model.GeoResult;
import com.parade.wrisk.service.GeocodingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/geocode")
public class GeocodingController {
    private final GeocodingService service;

    public GeocodingController(GeocodingService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<GeoResult>> geocode(@RequestParam("query") String query) {
        return ResponseEntity.ok(service.search(query));
    }
}
