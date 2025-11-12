package org.example;

/**
 * Data Transfer Object representing weather information for a city.
 */
public record WeatherData(
        String city,
        String country,
        double temperature,
        double feelsLike,
        int humidity,
        int pressure,
        String weather,
        double windSpeed,
        long timestamp)
{
}
