package model;

import java.util.Collections;
import java.util.List;

public class WeatherReport {
    private final CityLocation location;
    private final double temperatureC;
    private final double apparentTempC;
    private final int humidityPercent;
    private final double windSpeedKmh;
    private final int weatherCode;
    private final String condition;
    private final String observedAt;
    private final List<DailyForecast> dailyForecasts;
    private final boolean fromCache;

    public WeatherReport(CityLocation location, double temperatureC, double apparentTempC,
                         int humidityPercent, double windSpeedKmh, int weatherCode,
                         String condition, String observedAt, List<DailyForecast> dailyForecasts,
                         boolean fromCache) {
        this.location = location;
        this.temperatureC = temperatureC;
        this.apparentTempC = apparentTempC;
        this.humidityPercent = humidityPercent;
        this.windSpeedKmh = windSpeedKmh;
        this.weatherCode = weatherCode;
        this.condition = condition;
        this.observedAt = observedAt;
        this.dailyForecasts = dailyForecasts == null ? List.of() : List.copyOf(dailyForecasts);
        this.fromCache = fromCache;
    }

    public CityLocation getLocation() {
        return location;
    }

    public double getTemperatureC() {
        return temperatureC;
    }

    public double getApparentTempC() {
        return apparentTempC;
    }

    public int getHumidityPercent() {
        return humidityPercent;
    }

    public double getWindSpeedKmh() {
        return windSpeedKmh;
    }

    public int getWeatherCode() {
        return weatherCode;
    }

    public String getCondition() {
        return condition;
    }

    public String getObservedAt() {
        return observedAt;
    }

    public List<DailyForecast> getDailyForecasts() {
        return Collections.unmodifiableList(dailyForecasts);
    }

    public boolean isFromCache() {
        return fromCache;
    }
}