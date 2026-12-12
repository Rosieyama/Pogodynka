package com.example.demo;

public class WeatherException extends RuntimeException {

    private final Integer statusCode;

    public WeatherException(String message) {
        super(message);
        this.statusCode = null;
    }

    public WeatherException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = null;
    }

    public WeatherException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public Integer getStatusCode() {
        return statusCode;
    }
}
