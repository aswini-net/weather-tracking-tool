package model;

public class CityLocation {
    private final String name;
    private final String region;
    private final String country;
    private final double latitude;
    private final double longitude;

    public CityLocation(String name, String region, String country, double latitude, double longitude) {
        this.name = name;
        this.region = region == null ? "" : region;
        this.country = country == null ? "" : country;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getName() {
        return name;
    }

    public String getRegion() {
        return region;
    }

    public String getCountry() {
        return country;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getDisplayName() {
        if (!region.isBlank() && !country.isBlank()) {
            return name + ", " + region + ", " + country;
        }
        if (!country.isBlank()) {
            return name + ", " + country;
        }
        return name;
    }
}