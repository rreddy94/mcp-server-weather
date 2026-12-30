package com.example.mcp.weather.service;

import com.example.mcp.weather.model.WeatherResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@Slf4j
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    @McpTool(description = "Gets the temperature (in celsius) for a specific location")
    public WeatherResponse getTemperature(
            @McpToolParam(description = "The location latitude") double latitude,
            @McpToolParam(description = "The location longitude") double longitude
    ) {
        log.info("Fetching the temperature for a specific location with latitude: {}, longitude: {}", latitude, longitude);

        return RestClient.create().get()
                .uri("https://api.open-meteo.com/v1/forecast?latitude={latitude}&longitude={longitude}&current=temperature_2m",
                latitude, longitude)
                .retrieve()
                .body(WeatherResponse.class);

    }


}
