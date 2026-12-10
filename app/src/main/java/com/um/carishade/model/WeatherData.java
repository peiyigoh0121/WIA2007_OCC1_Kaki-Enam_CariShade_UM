
package com.um.carishade.model;

public class WeatherData {

    private final double temperature;
    private final int humidity;
    private final double uvIndex;

    public WeatherData(double temperature,
                       int humidity,
                       double uvIndex) {
        this.temperature = temperature;
        this.humidity = humidity;
        this.uvIndex = uvIndex;
    }

    public double getTemperature() {
        return temperature;
    }

    public int getHumidity() {
        return humidity;
    }

    public double getUvIndex() {
        return uvIndex;
    }
}
