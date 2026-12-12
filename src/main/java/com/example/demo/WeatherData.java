package com.example.demo;

public record WeatherData(
        double temperature,
        double windSpeed,
        String updateTime,
        String fullDateTime,
        WeatherRecord record
) {
    public String formattedTemperature() {
        return temperature + " °C";
    }

    public String formattedWindSpeed() {
        return windSpeed + " km/h";
    }
}
