# Weather Tracking Tool (Java Swing & Open-Meteo)

## Internship & Project Details

- **Full Name:** ASWINI R
- **Intern ID:** CIS954
- **No. of Weeks:** 4 Weeks
- **Project Name:** Weather Tracking Tool
- **Project Scope:** A modular Java 17+ Swing desktop weather dashboard using `java.net.http.HttpClient` and the Open-Meteo Geocoding & Forecast APIs with zero external dependencies. Features city search, quick-city presets, Celsius/Fahrenheit toggle, dynamic Light/Dark mode themes, vector weather icons, 4 KPI metric tiles, a custom-painted gradient 7-day temperature range strip, zebra-striped forecast breakdown, and clearable local JSON cache fallback.

---

## Features

- **Live Geocoding & Forecast:** Queries Open-Meteo (`geocoding-api.open-meteo.com` and `api.open-meteo.com`) directly with no API key required.
- **Quick Presets & City Search:** Search any city globally or click preset chips (`Chennai`, `Bengaluru`, `Mumbai`, `Delhi`, `Hyderabad`, `London`) with active selection highlighting.
- **Dynamic Light / Dark Mode:** Toggle cleanly between Light and Dark themes across all cards, KPI tiles, tables, lists, vector icons, and charts.
- **Vector Weather Icons (`WeatherIconPanel`):** Custom Swing `paintComponent` badges that render crisp sun, cloud, rain, and storm icons matching WMO weather codes.
- **4 KPI Metric Tiles:** Displays `FEELS LIKE`, `HUMIDITY`, `WIND`, and `RAIN TODAY` in structured rounded summary cards.
- **Gradient Temperature Strip (`TemperatureStripPanel`):** Draws daily min-to-max temperature range bars using cool-to-warm gradients paired with rain-probability pills.
- **Unit Toggle (`°C` / `°F`):** Instant conversion across hero metrics, KPI tiles, range bars, forecast table, and recent history.
- **Clearable Offline Cache:** Persists recent searches to `data/weather_history.json` with `LIVE` / `CACHED` badges and a **Clear** button to wipe cached history.

---

## Tech Stack & Prerequisites

- **Java:** JDK 17 or higher
- **Networking:** `java.net.http.HttpClient` (standard library)
- **Persistence:** Custom JSON read/write via `java.nio.file`
- **GUI Framework:** Java Swing & AWT (`javax.swing`, `java.awt`)

---

## Project Structure

    WeatherTrackerApp/
    ├── src/
    │   ├── model/
    │   │   ├── CityLocation.java
    │   │   ├── DailyForecast.java
    │   │   └── WeatherReport.java
    │   ├── service/
    │   │   └── WeatherService.java
    │   ├── ui/
    │   │   ├── TemperatureStripPanel.java
    │   │   ├── WeatherFrame.java
    │   │   └── WeatherIconPanel.java
    │   └── Main.java
    ├── data/
    ├── screenshots/
    │   ├── 01-live-weather-dashboard.png
    │   ├── 02-dark-mode-and-unit-toggle.png
    │   └── 03-cached-history-and-cities.png
    ├── .gitignore
    └── README.md

---

## How to Run

### Option 1: VS Code
1. Open `WeatherTrackerApp` in **Visual Studio Code**.
2. Open `src/Main.java`.
3. Click **Run** above `main`.

### Option 2: Terminal
Compile and run from the project root:

    javac -d out src/model/*.java src/service/*.java src/ui/*.java src/Main.java
    java -cp out Main

---

## Screenshots

### 1. Live Weather Dashboard (Light Mode)
![Live Weather Dashboard](screenshots/01-live-weather-dashboard.png)

### 2. Dark Mode & Unit Toggle (°F)
![Dark Mode and Unit Toggle](screenshots/02-dark-mode-and-unit-toggle.png)

### 3. Cached History & Multi-City Tracking
![Cached History and Cities](screenshots/03-cached-history-and-cities.png)