package ru.skillfactory.weather;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class WeatherService {
    
    private static final String API_KEY = "5496b044-58b4-47ea-8503-fea7af61d1c2";
    private static final String API_BASE_URL = "https://api.weather.yandex.ru/v2/forecast";
    private static final double DEFAULT_LAT = 55.75;
    private static final double DEFAULT_LON = 37.62;
    private static final int FORECAST_LIMIT = 7;
    
    private final Gson gson;
    private final HttpClient httpClient;
    
    public WeatherService() {
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }
    
    public String fetchWeatherData(double lat, double lon, int limit) throws Exception {
        String urlString = String.format(java.util.Locale.US, "%s?lat=%.2f&lon=%.2f&limit=%d", 
                API_BASE_URL, lat, lon, limit);
        
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(urlString))
                .header("X-Yandex-Weather-Key", API_KEY)
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            throw new RuntimeException("HTTP error code: " + response.statusCode());
        }
        
        return response.body();
    }
    
    public int getCurrentTemperature(String jsonResponse) {
        JsonObject jsonObject = gson.fromJson(jsonResponse, JsonObject.class);
        JsonObject fact = jsonObject.getAsJsonObject("fact");
        return fact.get("temp").getAsInt();
    }
    
    public double calculateAverageTemperature(String jsonResponse, int limit) {
        JsonObject jsonObject = gson.fromJson(jsonResponse, JsonObject.class);
        JsonArray forecasts = jsonObject.getAsJsonArray("forecasts");
        
        double sum = 0;
        int count = 0;
        int elementsToProcess = Math.min(limit, forecasts.size());
        
        for (int i = 0; i < elementsToProcess; i++) {
            JsonObject forecast = forecasts.get(i).getAsJsonObject();
            JsonObject parts = forecast.getAsJsonObject("parts");
            JsonObject day = parts.getAsJsonObject("day");
            
            if (day.has("temp_avg")) {
                int tempAvg = day.get("temp_avg").getAsInt();
                sum += tempAvg;
                count++;
            }
        }
        
        return count > 0 ? sum / count : 0;
    }
    
    public String formatJson(String jsonResponse) {
        JsonObject jsonObject = gson.fromJson(jsonResponse, JsonObject.class);
        return gson.toJson(jsonObject);
    }
    
    public static void main(String[] args) {
        WeatherService service = new WeatherService();
        
        try {
            System.out.println("=".repeat(80));
            System.out.println("СЕРВИС ПОЛУЧЕНИЯ МЕТЕОРОЛОГИЧЕСКИХ ДАННЫХ");
            System.out.println("=".repeat(80));
            System.out.println();
            
            double lat = DEFAULT_LAT;
            double lon = DEFAULT_LON;
            int limit = FORECAST_LIMIT;
            
            System.out.printf(java.util.Locale.US, "Запрос погоды для координат: lat=%.2f, lon=%.2f%n", lat, lon);
            System.out.printf("Количество дней прогноза: %d%n", limit);
            System.out.println();
            
            System.out.println("Отправка запроса к Yandex Weather API...");
            String jsonResponse = service.fetchWeatherData(lat, lon, limit);
            
            System.out.println("Ответ получен успешно!");
            System.out.println();
            
            System.out.println("=".repeat(80));
            System.out.println("ПОЛНЫЙ JSON ОТВЕТ ОТ СЕРВИСА:");
            System.out.println("=".repeat(80));
            System.out.println(service.formatJson(jsonResponse));
            System.out.println();
            
            int currentTemp = service.getCurrentTemperature(jsonResponse);
            System.out.println("=".repeat(80));
            System.out.println("ТЕКУЩАЯ ТЕМПЕРАТУРА (fact.temp):");
            System.out.println("=".repeat(80));
            System.out.printf(java.util.Locale.US, "Текущая температура: %d°C%n", currentTemp);
            System.out.println();
            
            double avgTemp = service.calculateAverageTemperature(jsonResponse, limit);
            System.out.println("=".repeat(80));
            System.out.println("СРЕДНЯЯ ТЕМПЕРАТУРА ПО ПРОГНОЗУ:");
            System.out.println("=".repeat(80));
            System.out.printf(java.util.Locale.US, "Средняя температура за %d дней: %.1f°C%n", limit, avgTemp);
            System.out.println("=".repeat(80));
            
        } catch (Exception e) {
            System.err.println("Ошибка при получении данных о погоде:");
            e.printStackTrace();
            System.exit(1);
        }
    }
}

