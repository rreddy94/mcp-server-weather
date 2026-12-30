package com.example.mcp.weather.model;

import java.time.LocalDateTime;

public record WeatherResponse(Current current) {
    public record Current(LocalDateTime time, int interval, double temperature_2m) {}
}
