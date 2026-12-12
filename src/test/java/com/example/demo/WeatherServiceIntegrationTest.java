package com.example.demo;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Testy integracyjne WeatherService (HTTP / JSON z lokalnym HttpServer)")
class WeatherServiceIntegrationTest {

    private HttpServer server;
    private String baseUrl;
    private Clock fixedClock;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        fixedClock = Clock.fixed(Instant.parse("2026-05-14T12:30:45Z"), ZoneId.of("UTC"));
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("HTTP 200 + poprawny JSON: poprawne pobranie i sparsowanie danych pogodowych")
    void shouldFetchAndParseWeatherWhenServerReturns200WithValidJson() {
        // Arrange
        String responseBody = """
                {
                  "latitude": 51.77,
                  "longitude": 19.46,
                  "current": {
                    "temperature_2m": 21.3,
                    "wind_speed_10m": 8.7
                  }
                }
                """;
        registerEndpoint("/weather-ok", 200, responseBody);
        WeatherService service = createService("/weather-ok");

        // Act
        WeatherData result = service.fetchWeather();

        // Assert
        assertEquals(21.3, result.temperature());
        assertEquals(8.7, result.windSpeed());
        assertEquals("21.3 °C", result.formattedTemperature());
        assertEquals("8.7 km/h", result.formattedWindSpeed());
        assertEquals("12:30:45", result.updateTime());
        assertEquals("2026-05-14 12:30:45", result.fullDateTime());
        assertEquals(new WeatherRecord("2026-05-14 12:30:45", "Łódź", "21.3", "8.7"), result.record());
    }

    @Test
    @DisplayName("HTTP 200 + poprawny JSON (asynchronicznie): fetchWeatherAsync zwraca poprawne dane")
    void shouldFetchWeatherAsynchronouslyWhenServerReturns200() {
        // Arrange
        String responseBody = """
                {
                  "current": {
                    "temperature_2m": -5.5,
                    "wind_speed_10m": 0.0
                  }
                }
                """;
        registerEndpoint("/weather-async-ok", 200, responseBody);
        WeatherService service = createService("/weather-async-ok");

        // Act
        WeatherData result = service.fetchWeatherAsync().join();

        // Assert
        assertEquals(-5.5, result.temperature());
        assertEquals(0.0, result.windSpeed());
        assertEquals("-5.5 °C", result.formattedTemperature());
        assertEquals("0.0 km/h", result.formattedWindSpeed());
        assertEquals(new WeatherRecord("2026-05-14 12:30:45", "Łódź", "-5.5", "0.0"), result.record());
    }

    @Test
    @DisplayName("HTTP 500: odpowiedź błędu serwera jest obsługiwana przez WeatherException z kodem 500 i komunikatem")
    void shouldThrowWeatherExceptionWhenServerReturns500() {
        // Arrange
        registerEndpoint("/weather-error", 500, "Internal Server Error");
        WeatherService service = createService("/weather-error");

        // Act
        WeatherException exception = assertThrows(WeatherException.class, service::fetchWeather);

        // Assert
        assertEquals(500, exception.getStatusCode());
        assertEquals("Błąd serwera (kod: 500)", exception.getMessage());
    }

    @Test
    @DisplayName("HTTP 500 (asynchronicznie): fetchWeatherAsync kończy się wyjątkiem WeatherException z kodem 500")
    void shouldCompleteExceptionallyAsyncWhenServerReturns500() {
        // Arrange
        registerEndpoint("/weather-async-error", 500, "Internal Server Error");
        WeatherService service = createService("/weather-async-error");

        // Act
        CompletionException completionException = assertThrows(
                CompletionException.class,
                () -> service.fetchWeatherAsync().join()
        );

        // Assert
        WeatherException cause = assertInstanceOf(WeatherException.class, completionException.getCause());
        assertEquals(500, cause.getStatusCode());
        assertEquals("Błąd serwera (kod: 500)", cause.getMessage());
    }

    @Test
    @DisplayName("HTTP 200 + błędny JSON: obsługa uszkodzonego ciała odpowiedzi przez WeatherException")
    void shouldThrowWeatherExceptionWhenServerReturns200WithInvalidJson() {
        // Arrange
        registerEndpoint("/weather-invalid-json", 200, "{ uszkodzony json");
        WeatherService service = createService("/weather-invalid-json");

        // Act
        WeatherException exception = assertThrows(WeatherException.class, service::fetchWeather);

        // Assert
        assertNull(exception.getStatusCode());
        assertTrue(exception.getMessage().contains("Błąd odczytu danych JSON"));
    }

    private WeatherService createService(String path) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        return new WeatherService(client, new WeatherParser(), baseUrl + path, "Łódź", fixedClock);
    }

    private void registerEndpoint(String path, int statusCode, String body) {
        server.createContext(path, exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
    }
}
