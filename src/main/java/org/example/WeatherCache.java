package org.example;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Thread-safe cache for storing WeatherData objects.
 */
public class WeatherCache {

    private final Map<String, WeatherData> cache = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<String> order = new ConcurrentLinkedQueue<>();
    private final int maxCities;
    private final long ttlMillis;

    public WeatherCache(int maxCities, long ttlMillis) {
        this.maxCities = maxCities;
        this.ttlMillis = ttlMillis;
    }

    /**
     * Returns cached WeatherData if valid, otherwise null.
     */
    public WeatherData get(String city) {
        String key = city.toLowerCase();
        WeatherData entry = cache.get(key);
        if (entry != null && !isExpired(entry)) {
            return entry;
        }
        cache.remove(key);
        order.remove(key);
        return null;
    }

    /**
     * Puts new WeatherData into the cache.
     */
    public void put(String city, WeatherData data) {
        String key = city.toLowerCase();
        if (cache.size() >= maxCities && !cache.containsKey(key)) {
            String oldest = order.poll();
            if (oldest != null) cache.remove(oldest);
        }
        cache.put(key, data);
        order.remove(key);
        order.add(key);
    }

    /**
     * Returns iterable of cached city names.
     */
    public Iterable<String> getCities() {
        return cache.keySet();
    }

    /**
     * Checks if a cached entry is expired.
     */
    private boolean isExpired(WeatherData data) {
        return System.currentTimeMillis() - data.timestamp() > ttlMillis;
    }

}
