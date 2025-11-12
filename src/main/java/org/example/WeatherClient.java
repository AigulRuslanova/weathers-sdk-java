package org.example;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Main SDK client for fetching weather data.
 * Supports caching, on-demand and polling modes.
 */
public class WeatherClient {

    public static final String URL_TEMPLATE = "https://api.openweathermap.org/data/2.5/weather?q=%s&appid=%s&units=metric&lang=en";
    public static final String NAME_PARAM = "name";
    public static final String SYS_PARAM = "sys";
    public static final String MAIN_PARAN = "main";
    public static final String WEATHER_PARAM = "weather";
    public static final String WIND_PARAM = "wind";
    public static final String COUNTRY_PARAM = "country";
    public static final String TEMP_PARAM = "temp";
    public static final String FEELS_LIKE_PARAM = "feels_like";
    public static final String HUMIDITY_PARAM = "humidity";
    public static final String PRESSURE_PARAM = "pressure";
    public static final String DESCRIPTION_PARAM = "description";
    public static final String SPEED_PARAM = "speed";

    private final String apiKey;
    private final HttpClient httpClient;
    private final WeatherCache cache;
    private final long pollingIntervalMillis;
    private ScheduledExecutorService scheduler;

    private static final ConcurrentHashMap<String, WeatherClient> instances = new ConcurrentHashMap<>();
    private static final long CACHE_TTL = 10 * 60 * 1000; // 10 minutes

    public WeatherClient(String apiKey, Mode mode, long pollingIntervalMillis) throws WeatherClientException {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new WeatherClientException("API key is required!");
        }

        if (instances.containsKey(apiKey)) {
            throw new WeatherClientException("A client with this API key already exists!");
        }
        instances.put(apiKey, this);


        this.apiKey = apiKey;
        this.pollingIntervalMillis = pollingIntervalMillis;
        this.httpClient = HttpClient.newHttpClient();
        this.cache = new WeatherCache(10, CACHE_TTL);

        if (mode == Mode.POLLING) {
            startPolling();
        }
    }

    public WeatherData getWeather(String city) throws WeatherClientException {
        WeatherData cached = cache.get(city);
        if (cached != null) return cached;

        WeatherData data = fetchWeatherFromApi(city, apiKey);
        cache.put(city, data);
        return data;
    }

    private WeatherData fetchWeatherFromApi(String city, String key) throws WeatherClientException {
        try {
            String url = String.format(URL_TEMPLATE, city, key);

            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            int status = response.statusCode();
            if (status == 401) throw new WeatherClientException("Invalid API key");
            if (status == 404) throw new WeatherClientException("City '" + city + "' not found");
            if (status != 200) throw new WeatherClientException("API error: " + response.body());

            var apiResponse = new org.json.JSONObject(response.body());

            return new WeatherData(
                    apiResponse.getString(NAME_PARAM),
                    apiResponse.getJSONObject(SYS_PARAM).getString(COUNTRY_PARAM),
                    apiResponse.getJSONObject(MAIN_PARAN).getDouble(TEMP_PARAM),
                    apiResponse.getJSONObject(MAIN_PARAN).getDouble(FEELS_LIKE_PARAM),
                    apiResponse.getJSONObject(MAIN_PARAN).getInt(HUMIDITY_PARAM),
                    apiResponse.getJSONObject(MAIN_PARAN).getInt(PRESSURE_PARAM),
                    apiResponse.getJSONArray(WEATHER_PARAM).getJSONObject(0).getString(DESCRIPTION_PARAM),
                    apiResponse.getJSONObject(WIND_PARAM).getDouble(SPEED_PARAM),
                    System.currentTimeMillis()
            );

        } catch (WeatherClientException e) {
            throw e;
        } catch (Exception e) {
            throw new WeatherClientException("Unexpected error while fetching weather data: " + e.getMessage());
        }
    }

    private void startPolling() {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            for (String city : cache.getCities()) {
                try {
                    WeatherData updated = fetchWeatherFromApi(city, this.apiKey);
                    cache.put(city, updated);
                } catch (WeatherClientException ignored) {}
            }
        }, 0, pollingIntervalMillis, TimeUnit.MILLISECONDS);
    }

    private void stopPolling() {
        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
        }
    }

    public static void deleteInstance(String apiKey) {
        WeatherClient client = instances.remove(apiKey);
        if (client != null) client.stopPolling();
    }
}
