package service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import model.CityLocation;
import model.DailyForecast;
import model.WeatherReport;

public class WeatherService {
    private static final String GEOCODE_URL =
            "https://geocoding-api.open-meteo.com/v1/search?name=%s&count=1&language=en&format=json";
    private static final String FORECAST_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
            + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m"
            + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"
            + "&timezone=auto&forecast_days=7";

    private static final Path CACHE_FILE = Paths.get("data", "weather_history.json");

    private final HttpClient httpClient;
    private final Map<String, WeatherReport> historyCache = new LinkedHashMap<>();

    public WeatherService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        loadCacheFromDisk();
    }

    public static double toDisplayTemp(double tempC, boolean fahrenheit) {
        return fahrenheit ? (tempC * 9.0 / 5.0) + 32.0 : tempC;
    }

    public static String formatTemp(double tempC, boolean fahrenheit) {
        return String.format("%.1f%s", toDisplayTemp(tempC, fahrenheit), fahrenheit ? "°F" : "°C");
    }

    public WeatherReport fetchWeather(String cityQuery) throws IOException, InterruptedException {
        String cleanQuery = cityQuery == null ? "" : cityQuery.trim();
        if (cleanQuery.isEmpty()) {
            throw new IOException("Please enter a city name.");
        }

        try {
            CityLocation location = geocodeCity(cleanQuery);
            String forecastUrl = String.format(java.util.Locale.US, FORECAST_URL,
                    location.getLatitude(), location.getLongitude());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(forecastUrl))
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IOException("Forecast API returned HTTP " + response.statusCode());
            }

            WeatherReport report = parseForecast(location, response.body(), false);
            cacheReport(report);
            return report;
        } catch (IOException | InterruptedException ex) {
            WeatherReport cached = findCachedByName(cleanQuery);
            if (cached != null) {
                return new WeatherReport(
                        cached.getLocation(),
                        cached.getTemperatureC(),
                        cached.getApparentTempC(),
                        cached.getHumidityPercent(),
                        cached.getWindSpeedKmh(),
                        cached.getWeatherCode(),
                        cached.getCondition(),
                        cached.getObservedAt(),
                        cached.getDailyForecasts(),
                        true
                );
            }
            throw ex;
        }
    }

    public List<WeatherReport> getRecentReports() {
        List<WeatherReport> list = new ArrayList<>(historyCache.values());
        java.util.Collections.reverse(list);
        return list;
    }

    private CityLocation geocodeCity(String cityName) throws IOException, InterruptedException {
        String encoded = URLEncoder.encode(cityName, StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(String.format(GEOCODE_URL, encoded)))
                .timeout(Duration.ofSeconds(12))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Geocoding API returned HTTP " + response.statusCode());
        }

        String body = response.body();
        String resultsBlock = extractObjectArrayFirst(body, "results");
        if (resultsBlock == null) {
            throw new IOException("City not found: '" + cityName + "'.");
        }

        String name = extractString(resultsBlock, "name", cityName);
        String region = extractString(resultsBlock, "admin1", "");
        String country = extractString(resultsBlock, "country", "");
        double lat = extractDouble(resultsBlock, "latitude", 0.0);
        double lon = extractDouble(resultsBlock, "longitude", 0.0);

        return new CityLocation(name, region, country, lat, lon);
    }

    private WeatherReport parseForecast(CityLocation location, String body, boolean fromCache) {
        String currentBlock = extractObject(body, "current");
        double tempC = extractDouble(currentBlock, "temperature_2m", 0.0);
        double apparentC = extractDouble(currentBlock, "apparent_temperature", tempC);
        int humidity = (int) Math.round(extractDouble(currentBlock, "relative_humidity_2m", 0.0));
        double windKmh = extractDouble(currentBlock, "wind_speed_10m", 0.0);
        int currentCode = (int) Math.round(extractDouble(currentBlock, "weather_code", 0.0));
        String observedAt = extractString(currentBlock, "time", "Just now").replace('T', ' ');

        String dailyBlock = extractObject(body, "daily");
        List<String> dates = extractStringArray(dailyBlock, "time");
        List<Double> maxTemps = extractDoubleArray(dailyBlock, "temperature_2m_max");
        List<Double> minTemps = extractDoubleArray(dailyBlock, "temperature_2m_min");
        List<Double> codes = extractDoubleArray(dailyBlock, "weather_code");
        List<Double> rainChances = extractDoubleArray(dailyBlock, "precipitation_probability_max");

        List<DailyForecast> dailyList = new ArrayList<>();
        int count = dates.size();
        for (int i = 0; i < count; i++) {
            String date = dates.get(i);
            int code = i < codes.size() ? (int) Math.round(codes.get(i)) : currentCode;
            double maxT = i < maxTemps.size() ? maxTemps.get(i) : tempC;
            double minT = i < minTemps.size() ? minTemps.get(i) : tempC;
            int rain = i < rainChances.size() ? (int) Math.round(rainChances.get(i)) : 0;
            dailyList.add(new DailyForecast(date, code, describeCode(code), minT, maxT, rain));
        }

        return new WeatherReport(
                location,
                tempC,
                apparentC,
                humidity,
                windKmh,
                currentCode,
                describeCode(currentCode),
                observedAt,
                dailyList,
                fromCache
        );
    }

    public static String describeCode(int code) {
        return switch (code) {
            case 0 -> "Clear Sky";
            case 1 -> "Mainly Clear";
            case 2 -> "Partly Cloudy";
            case 3 -> "Overcast";
            case 45, 48 -> "Foggy";
            case 51, 53, 55 -> "Drizzle";
            case 61, 63, 65 -> "Rain";
            case 66, 67 -> "Freezing Rain";
            case 71, 73, 75, 77 -> "Snow";
            case 80, 81, 82 -> "Rain Showers";
            case 85, 86 -> "Snow Showers";
            case 95 -> "Thunderstorm";
            case 96, 99 -> "Thunderstorm & Hail";
            default -> "Variable";
        };
    }

    private void cacheReport(WeatherReport report) {
        String key = report.getLocation().getName().toLowerCase();
        historyCache.remove(key);
        historyCache.put(key, report);
        saveCacheToDisk();
    }

    public void clearCache() {
        historyCache.clear();
        try {
            Files.deleteIfExists(CACHE_FILE);
        } catch (IOException ignored) {
        }
    }

    private WeatherReport findCachedByName(String query) {
        String q = query.toLowerCase();
        if (historyCache.containsKey(q)) {
            return historyCache.get(q);
        }
        for (Map.Entry<String, WeatherReport> entry : historyCache.entrySet()) {
            if (entry.getKey().contains(q) || q.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private void saveCacheToDisk() {
        try {
            Files.createDirectories(CACHE_FILE.getParent());
            StringBuilder sb = new StringBuilder("[\n");
            List<WeatherReport> reports = new ArrayList<>(historyCache.values());
            for (int i = 0; i < reports.size(); i++) {
                WeatherReport r = reports.get(i);
                CityLocation loc = r.getLocation();
                sb.append("  {")
                  .append("\"name\":\"").append(escapeJson(loc.getName())).append("\",")
                  .append("\"region\":\"").append(escapeJson(loc.getRegion())).append("\",")
                  .append("\"country\":\"").append(escapeJson(loc.getCountry())).append("\",")
                  .append("\"lat\":").append(loc.getLatitude()).append(",")
                  .append("\"lon\":").append(loc.getLongitude()).append(",")
                  .append("\"tempC\":").append(r.getTemperatureC()).append(",")
                  .append("\"feelsC\":").append(r.getApparentTempC()).append(",")
                  .append("\"humidity\":").append(r.getHumidityPercent()).append(",")
                  .append("\"windKmh\":").append(r.getWindSpeedKmh()).append(",")
                  .append("\"code\":").append(r.getWeatherCode()).append(",")
                  .append("\"condition\":\"").append(escapeJson(r.getCondition())).append("\",")
                  .append("\"observedAt\":\"").append(escapeJson(r.getObservedAt())).append("\"")
                  .append("}");
                if (i < reports.size() - 1) {
                    sb.append(",");
                }
                sb.append("\n");
            }
            sb.append("]\n");
            Files.writeString(CACHE_FILE, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private void loadCacheFromDisk() {
        if (!Files.exists(CACHE_FILE)) {
            return;
        }
        try {
            String json = Files.readString(CACHE_FILE, StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("\\{[^{}]+\\}").matcher(json);
            while (m.find()) {
                String obj = m.group();
                String name = extractString(obj, "name", "");
                if (name.isBlank()) {
                    continue;
                }
                CityLocation loc = new CityLocation(
                        name,
                        extractString(obj, "region", ""),
                        extractString(obj, "country", ""),
                        extractDouble(obj, "lat", 0.0),
                        extractDouble(obj, "lon", 0.0)
                );
                WeatherReport report = new WeatherReport(
                        loc,
                        extractDouble(obj, "tempC", 0.0),
                        extractDouble(obj, "feelsC", 0.0),
                        (int) Math.round(extractDouble(obj, "humidity", 0.0)),
                        extractDouble(obj, "windKmh", 0.0),
                        (int) Math.round(extractDouble(obj, "code", 0.0)),
                        extractString(obj, "condition", "Variable"),
                        extractString(obj, "observedAt", "Cached"),
                        List.of(),
                        true
                );
                historyCache.put(name.toLowerCase(), report);
            }
        } catch (IOException ignored) {
        }
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String extractObject(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\{");
        Matcher m = p.matcher(json);
        if (!m.find()) {
            return "";
        }
        int start = m.end() - 1;
        int depth = 0;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return json.substring(start, i + 1);
                }
            }
        }
        return "";
    }

    private static String extractObjectArrayFirst(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[\\s*\\{");
        Matcher m = p.matcher(json);
        if (!m.find()) {
            return null;
        }
        int start = m.end() - 1;
        int depth = 0;
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return json.substring(start, i + 1);
                }
            }
        }
        return null;
    }

    private static String extractString(String json, String key, String fallback) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : fallback;
    }

    private static double extractDouble(String json, String key, double fallback) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").matcher(json);
        if (!m.find()) {
            return fallback;
        }
        try {
            return Double.parseDouble(m.group(1));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static List<String> extractStringArray(String json, String key) {
        List<String> out = new ArrayList<>();
        Matcher arrMatch = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(json);
        if (!arrMatch.find()) {
            return out;
        }
        Matcher item = Pattern.compile("\"([^\"]*)\"").matcher(arrMatch.group(1));
        while (item.find()) {
            out.add(item.group(1));
        }
        return out;
    }

    private static List<Double> extractDoubleArray(String json, String key) {
        List<Double> out = new ArrayList<>();
        Matcher arrMatch = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\\[([^\\]]*)\\]").matcher(json);
        if (!arrMatch.find()) {
            return out;
        }
        Matcher item = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(arrMatch.group(1));
        while (item.find()) {
            try {
                out.add(Double.parseDouble(item.group(0)));
            } catch (NumberFormatException ignored) {
            }
        }
        return out;
    }
}