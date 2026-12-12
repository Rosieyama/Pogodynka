package com.example.demo;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class WeatherParser {

    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    public static final DateTimeFormatter FULL_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public String formatTime(LocalDateTime dateTime) {
        Objects.requireNonNull(dateTime, "Znacznik czasu nie może być null.");
        return dateTime.format(TIME_FORMATTER);
    }

    public String formatFullDate(LocalDateTime dateTime) {
        Objects.requireNonNull(dateTime, "Znacznik czasu nie może być null.");
        return dateTime.format(FULL_DATE_FORMATTER);
    }

    public WeatherData parse(String jsonBody, String city) {
        return parse(jsonBody, city, LocalDateTime.now());
    }

    public WeatherData parse(String jsonBody, String city, LocalDateTime timestamp) {
        if (jsonBody == null || jsonBody.isBlank()) {
            throw new WeatherException("Błąd odczytu danych JSON: pusta odpowiedź.");
        }
        if (city == null || city.isBlank()) {
            throw new WeatherException("Nazwa miejscowości nie może być pusta.");
        }
        if (timestamp == null) {
            throw new WeatherException("Znacznik czasu nie może być null.");
        }

        try {
            JSONObject json = new JSONObject(jsonBody);
            if (!json.has("current") || json.isNull("current")) {
                throw new WeatherException("Błąd odczytu danych JSON: brak obiektu 'current'.");
            }

            JSONObject current = json.getJSONObject("current");
            double temperature = readRequiredDouble(current, "temperature_2m");
            double windSpeed = readRequiredDouble(current, "wind_speed_10m");

            String updateTime = formatTime(timestamp);
            String fullDateTime = formatFullDate(timestamp);

            WeatherRecord record = new WeatherRecord(
                    fullDateTime,
                    city,
                    String.valueOf(temperature),
                    String.valueOf(windSpeed)
            );

            return new WeatherData(temperature, windSpeed, updateTime, fullDateTime, record);
        } catch (WeatherException e) {
            throw e;
        } catch (JSONException e) {
            throw new WeatherException("Błąd odczytu danych JSON.", e);
        }
    }

    private double readRequiredDouble(JSONObject object, String fieldName) {
        if (!object.has(fieldName) || object.isNull(fieldName)) {
            throw new WeatherException("Błąd odczytu danych JSON: brak wymaganego pola '" + fieldName + "'.");
        }
        Object rawValue = object.get(fieldName);
        if (!(rawValue instanceof Number number)) {
            throw new WeatherException("Błąd odczytu danych JSON: pole '" + fieldName + "' musi być liczbą.");
        }
        double value = number.doubleValue();
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new WeatherException("Błąd odczytu danych JSON: nieprawidłowa wartość liczbowa pola '" + fieldName + "'.");
        }
        return value;
    }
}
