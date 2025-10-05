package com.spaceapps.parade;

import com.spaceapps.parade.api.GeocodeProxyHandler;
import com.spaceapps.parade.api.LikelihoodHandler;
import com.spaceapps.parade.api.StaticFileHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ParadeWeatherApp {
    public static void main(String[] args) throws IOException {
        int port = getPortFromEnvOrDefault("PORT", 8080);

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/likelihood", new LikelihoodHandler());
        server.createContext("/api/geocode", new GeocodeProxyHandler());
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors())));
        server.start();
        System.out.println("Parade Weather server running on http://localhost:" + port);
    }

    private static int getPortFromEnvOrDefault(String key, int defaultValue) {
        String v = System.getenv(key);
        if (v == null) return defaultValue;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
