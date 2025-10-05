# Will It Rain On My Parade? (Java)

A sleek, judge-friendly Java 21 app that predicts the likelihood of "very hot", "very cold", "very windy", "very wet", and "very uncomfortable" for a future date and chosen location.

- Backend: Java 21 built-in HTTP server + Open‑Meteo forecast (future capable)
- Frontend: Leaflet map, search, date picker, animated meters
- No external server framework needed (runs anywhere with Java 21)

## Run in VS Code
1. Install extensions: "Extension Pack for Java".
2. Open folder `parade-weather` in VS Code.
3. Use the Run and Debug panel and start "Launch ParadeWeatherApp".
4. Open http://localhost:8080 in your browser.

## Run via CLI
```bash
# compile
javac -cp target/lib/* -d target $(find src/main/java -name "*.java")
# run
java -cp target:target/lib/* com.spaceapps.parade.ParadeWeatherApp
```

## Build with Maven (optional)
```bash
mvn -q -f pom.xml package
java -cp target/parade-weather-0.1.0.jar:target/lib/* com.spaceapps.parade.ParadeWeatherApp
```

## API
- POST `/api/likelihood` JSON body: `{ latitude, longitude, isoDate: "YYYY-MM-DD", unit: "metric|imperial", timezone }`
- GET `/api/geocode?q=search`

## Notes
- Forecast data provided by Open‑Meteo; geocoding via OpenStreetMap Nominatim.
- The model converts raw forecast into human-friendly likelihood meters and thresholds.
