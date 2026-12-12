package com.example.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Testy jednostkowe WeatherParser (izolacja od sieci i JavaFX)")
class WeatherParserTest {

    private WeatherParser parser;

    @BeforeEach
    void setUp() {
        parser = new WeatherParser();
    }

    // ==================== Poprawny JSON (klasa równoważności poprawna) ====================

    @Test
    @DisplayName("Poprawny JSON: odczyt temperature_2m i wind_speed_10m, formatowanie czasu oraz utworzenie WeatherRecord")
    void shouldParseValidJsonFormatTimeAndCreateWeatherRecord() {
        // Arrange
        String json = """
                {
                  "latitude": 51.77,
                  "longitude": 19.46,
                  "current": {
                    "temperature_2m": 18.5,
                    "wind_speed_10m": 12.4
                  }
                }
                """;
        String city = "Łódź";
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 9, 5, 3);

        // Act
        WeatherData result = parser.parse(json, city, timestamp);

        // Assert
        assertEquals(18.5, result.temperature());
        assertEquals(12.4, result.windSpeed());
        assertEquals("18.5 °C", result.formattedTemperature());
        assertEquals("12.4 km/h", result.formattedWindSpeed());
        assertEquals("09:05:03", result.updateTime());
        assertEquals("2026-05-14 09:05:03", result.fullDateTime());

        WeatherRecord expectedRecord = new WeatherRecord("2026-05-14 09:05:03", "Łódź", "18.5", "12.4");
        assertEquals(expectedRecord, result.record());
    }

    // ==================== Wartości brzegowe ====================

    @Test
    @DisplayName("Wartości brzegowe: zerowa prędkość wiatru (0.0 km/h) oraz zerowa temperatura (0.0 °C)")
    void shouldHandleZeroWindSpeedAndZeroTemperature() {
        // Arrange
        String json = """
                {
                  "current": {
                    "temperature_2m": 0.0,
                    "wind_speed_10m": 0.0
                  }
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 1, 1, 0, 0, 0);

        // Act
        WeatherData result = parser.parse(json, "Łódź", timestamp);

        // Assert
        assertEquals(0.0, result.temperature());
        assertEquals(0.0, result.windSpeed());
        assertEquals("0.0 °C", result.formattedTemperature());
        assertEquals("0.0 km/h", result.formattedWindSpeed());
        assertEquals("00:00:00", result.updateTime());
        assertEquals("2026-01-01 00:00:00", result.fullDateTime());
        assertEquals("0.0", result.record().temperature());
        assertEquals("0.0", result.record().windSpeed());
    }

    @Test
    @DisplayName("Wartości brzegowe: temperatura ujemna (-12.0 °C)")
    void shouldHandleNegativeTemperatureMinusTwelve() {
        // Arrange
        String json = """
                {
                  "current": {
                    "temperature_2m": -12.0,
                    "wind_speed_10m": 7.5
                  }
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 12, 31, 23, 59, 59);

        // Act
        WeatherData result = parser.parse(json, "Łódź", timestamp);

        // Assert
        assertEquals(-12.0, result.temperature());
        assertEquals("-12.0 °C", result.formattedTemperature());
        assertEquals("23:59:59", result.updateTime());
        assertEquals("2026-12-31 23:59:59", result.fullDateTime());
        assertEquals(new WeatherRecord("2026-12-31 23:59:59", "Łódź", "-12.0", "7.5"), result.record());
    }

    @Test
    @DisplayName("Wartości brzegowe: skrajnie ujemna temperatura (-40.0 °C) i brak wiatru (0.0 km/h)")
    void shouldHandleExtremeNegativeTemperatureMinusForty() {
        // Arrange
        String json = """
                {
                  "current": {
                    "temperature_2m": -40.0,
                    "wind_speed_10m": 0.0
                  }
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 2, 10, 6, 30, 0);

        // Act
        WeatherData result = parser.parse(json, "Łódź", timestamp);

        // Assert
        assertEquals(-40.0, result.temperature());
        assertEquals(0.0, result.windSpeed());
        assertEquals("-40.0 °C", result.formattedTemperature());
        assertEquals("0.0 km/h", result.formattedWindSpeed());
        assertEquals("-40.0", result.record().temperature());
        assertEquals("0.0", result.record().windSpeed());
    }

    // ==================== Niepoprawny lub niekompletny JSON (klasy negatywne) ====================

    @Test
    @DisplayName("Klasa negatywna: brak obiektu 'current' rzuca WeatherException")
    void shouldThrowExceptionWhenCurrentObjectIsMissing() {
        // Arrange
        String jsonWithoutCurrent = """
                {
                  "latitude": 51.77,
                  "longitude": 19.46
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 12, 0, 0);

        // Act
        WeatherException exception = assertThrows(
                WeatherException.class,
                () -> parser.parse(jsonWithoutCurrent, "Łódź", timestamp)
        );

        // Assert
        assertTrue(exception.getMessage().contains("current"));
    }

    @Test
    @DisplayName("Klasa negatywna: brak wymaganego pola 'wind_speed_10m' rzuca WeatherException")
    void shouldThrowExceptionWhenWindSpeedFieldIsMissing() {
        // Arrange
        String jsonWithoutWind = """
                {
                  "current": {
                    "temperature_2m": 15.0
                  }
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 12, 0, 0);

        // Act
        WeatherException exception = assertThrows(
                WeatherException.class,
                () -> parser.parse(jsonWithoutWind, "Łódź", timestamp)
        );

        // Assert
        assertTrue(exception.getMessage().contains("wind_speed_10m"));
    }

    @Test
    @DisplayName("Klasa negatywna: brak wymaganego pola 'temperature_2m' rzuca WeatherException")
    void shouldThrowExceptionWhenTemperatureFieldIsMissing() {
        // Arrange
        String jsonWithoutTemperature = """
                {
                  "current": {
                    "wind_speed_10m": 10.0
                  }
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 12, 0, 0);

        // Act
        WeatherException exception = assertThrows(
                WeatherException.class,
                () -> parser.parse(jsonWithoutTemperature, "Łódź", timestamp)
        );

        // Assert
        assertTrue(exception.getMessage().contains("temperature_2m"));
    }

    @Test
    @DisplayName("Klasa negatywna: pusty tekst lub same białe znaki rzucają WeatherException")
    void shouldThrowExceptionWhenJsonIsEmptyOrBlank() {
        // Arrange
        String emptyJson = "";
        String blankJson = "   \t\n  ";
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 12, 0, 0);

        // Act
        WeatherException emptyException = assertThrows(
                WeatherException.class,
                () -> parser.parse(emptyJson, "Łódź", timestamp)
        );
        WeatherException blankException = assertThrows(
                WeatherException.class,
                () -> parser.parse(blankJson, "Łódź", timestamp)
        );
        WeatherException nullException = assertThrows(
                WeatherException.class,
                () -> parser.parse(null, "Łódź", timestamp)
        );

        // Assert
        assertNotNull(emptyException.getMessage());
        assertNotNull(blankException.getMessage());
        assertNotNull(nullException.getMessage());
    }

    @Test
    @DisplayName("Klasa negatywna: błędna składnia JSON rzuca WeatherException")
    void shouldThrowExceptionWhenJsonSyntaxIsInvalid() {
        // Arrange
        String malformedJson = "{ \"current\": { \"temperature_2m\": 15.0, ";
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 12, 0, 0);

        // Act
        WeatherException exception = assertThrows(
                WeatherException.class,
                () -> parser.parse(malformedJson, "Łódź", timestamp)
        );

        // Assert
        assertTrue(exception.getMessage().contains("Błąd odczytu danych JSON"));
    }

    @Test
    @DisplayName("Klasa negatywna: nieliczbowa wartość pola w 'current' rzuca WeatherException")
    void shouldThrowExceptionWhenNumericFieldContainsText() {
        // Arrange
        String invalidTypeJson = """
                {
                  "current": {
                    "temperature_2m": "ciepło",
                    "wind_speed_10m": 5.0
                  }
                }
                """;
        LocalDateTime timestamp = LocalDateTime.of(2026, 5, 14, 12, 0, 0);

        // Act
        WeatherException exception = assertThrows(
                WeatherException.class,
                () -> parser.parse(invalidTypeJson, "Łódź", timestamp)
        );

        // Assert
        assertTrue(exception.getMessage().contains("temperature_2m"));
    }
}
