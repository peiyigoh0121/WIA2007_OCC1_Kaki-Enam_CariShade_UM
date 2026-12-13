
package com.um.carishade.data;

import com.um.carishade.model.WeatherData;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class WeatherRepository {

    private static final String API_URL =
            "https://api.open-meteo.com/v1/forecast"
                    + "?latitude=3.1200"
                    + "&longitude=101.6550"
                    + "&current=temperature_2m,"
                    + "relative_humidity_2m,uv_index"
                    + "&timezone=Asia%2FKuala_Lumpur";

    public WeatherData fetchWeather() throws Exception {

        URL url = new URL(API_URL);

        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();

            if (responseCode != 200) {
                throw new IOException(
                        "HTTP error: " + responseCode);
            }

            StringBuilder response = new StringBuilder();

            try (BufferedReader reader =
                         new BufferedReader(
                                 new InputStreamReader(
                                         connection.getInputStream()))) {

                String line;

                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            JSONObject json =
                    new JSONObject(response.toString());

            JSONObject current =
                    json.getJSONObject("current");

            double temperature =
                    current.getDouble("temperature_2m");

            int humidity =
                    current.getInt("relative_humidity_2m");

            double uvIndex =
                    current.getDouble("uv_index");

            if (Double.isNaN(uvIndex)
                    || Double.isInfinite(uvIndex)
                    || uvIndex < 0) {
                throw new IOException("Invalid UV index");
            }

            return new WeatherData(
                    temperature,
                    humidity,
                    uvIndex
            );

        } finally {
            connection.disconnect();
        }
    }
}
