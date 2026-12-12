package com.example.demo;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class WeatherService {

    public static final String DEFAULT_API_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=51.77&longitude=19.46&current=temperature_2m,wind_speed_10m";
    public static final String DEFAULT_CITY = "Łódź";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient client;
    private final WeatherParser parser;
    private final URI apiUri;
    private final String city;
    private final Clock clock;

    public WeatherService() {
        this(DEFAULT_API_URL, DEFAULT_CITY);
    }

    public WeatherService(String apiUrl, String city) {
        this(
                HttpClient.newBuilder().connectTimeout(TIMEOUT).build(),
                new WeatherParser(),
                apiUrl,
                city,
                Clock.systemDefaultZone()
        );
    }

    public WeatherService(HttpClient client, WeatherParser parser, String apiUrl, String city, Clock clock) {
        this.client = Objects.requireNonNull(client, "HttpClient nie może być null.");
        this.parser = Objects.requireNonNull(parser, "WeatherParser nie może być null.");
        this.apiUri = URI.create(Objects.requireNonNull(apiUrl, "URL API nie może być null."));
        this.city = Objects.requireNonNull(city, "Miejscowość nie może być null.");
        this.clock = Objects.requireNonNull(clock, "Clock nie może być null.");
    }

    public WeatherData fetchWeather() {
        HttpRequest request = buildRequest();
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return handleResponse(response);
        } catch (WeatherException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new WeatherException("Przerwano połączenie z serwerem.", e);
        } catch (IOException e) {
            throw new WeatherException("Brak połączenia z internetem lub serwerem.", e);
        }
    }

    public CompletableFuture<WeatherData> fetchWeatherAsync() {
        HttpRequest request = buildRequest();
        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(this::handleResponse);
    }

    private HttpRequest buildRequest() {
        return HttpRequest.newBuilder()
                .uri(apiUri)
                .timeout(TIMEOUT)
                .GET()
                .build();
    }

    private WeatherData handleResponse(HttpResponse<String> response) {
        int statusCode = response.statusCode();
        if (statusCode != 200) {
            throw new WeatherException("Błąd serwera (kod: " + statusCode + ")", statusCode);
        }
        LocalDateTime timestamp = LocalDateTime.now(clock);
        return parser.parse(response.body(), city, timestamp);
    }
}
