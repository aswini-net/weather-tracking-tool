package model;

public class DailyForecast {
    private final String date;
    private final int weatherCode;
    private final String condition;
    private final double minTempC;
    private final double maxTempC;
    private final int precipitationProbability;

    public DailyForecast(String date, int weatherCode, String condition,
                         double minTempC, double maxTempC, int precipitationProbability) {
        this.date = date;
        this.weatherCode = weatherCode;
        this.condition = condition;
        this.minTempC = minTempC;
        this.maxTempC = maxTempC;
        this.precipitationProbability = precipitationProbability;
    }

    public String getDate() {
        return date;
    }

    public int getWeatherCode() {
        return weatherCode;
    }

    public String getCondition() {
        return condition;
    }

    public double getMinTempC() {
        return minTempC;
    }

    public double getMaxTempC() {
        return maxTempC;
    }

    public int getPrecipitationProbability() {
        return precipitationProbability;
    }
}