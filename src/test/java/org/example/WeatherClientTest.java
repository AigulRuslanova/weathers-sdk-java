package org.example;

import org.junit.jupiter.api.*;
import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

public class WeatherClientTest {

    private static final String TEST_API_KEY = "test_key";

    @BeforeEach
    void clearInstances() throws Exception {
        Field field = WeatherClient.class.getDeclaredField("instances");
        field.setAccessible(true);
        ((ConcurrentHashMap<?, ?>) field.get(null)).clear();
    }

    @Test
    void testCreateClient() throws WeatherClientException {
        WeatherClient client = new WeatherClient(TEST_API_KEY, Mode.ON_DEMAND, 0);
        assertNotNull(client, "Client should be created successfully");
    }

    @Test
    void testDuplicateApiKeyThrowsException() throws WeatherClientException {
        new WeatherClient(TEST_API_KEY, Mode.ON_DEMAND, 0);
        assertThrows(WeatherClientException.class, () ->
                        new WeatherClient(TEST_API_KEY, Mode.ON_DEMAND, 0),
                "Duplicate API key should throw exception");
    }

    @Test
    void testCacheStoresAndReturnsData() throws WeatherClientException {
        new WeatherClient(TEST_API_KEY, Mode.ON_DEMAND, 0);

        WeatherData data = new WeatherData("Moscow", "RU", 10.5, 9.8, 60, 1012, "clear sky", 5.4, System.currentTimeMillis());

        WeatherCache cache = new WeatherCache(10, 600_000);
        cache.put("Moscow", data);

        WeatherData cached = cache.get("Moscow");
        assertNotNull(cached, "Cache should return stored data");
        assertEquals("Moscow", cached.city());
    }

    @Test
    void testCacheExpiration() throws InterruptedException {
        WeatherCache cache = new WeatherCache(10, 100); // TTL = 100 мс
        WeatherData data = new WeatherData("Paris", "FR", 12, 12, 55, 1000, "sunny", 3.5, System.currentTimeMillis());
        cache.put("Paris", data);

        Thread.sleep(150);
        assertNull(cache.get("Paris"), "Expired data should be removed from cache");
    }

    @SuppressWarnings("unchecked")
    @Test
    void testDeleteInstance() throws WeatherClientException {
        new WeatherClient(TEST_API_KEY, Mode.ON_DEMAND, 0);
        WeatherClient.deleteInstance(TEST_API_KEY);

        Field field;
        try {
            field = WeatherClient.class.getDeclaredField("instances");
            field.setAccessible(true);
            ConcurrentHashMap<String, WeatherClient> map = (ConcurrentHashMap<String, WeatherClient>) field.get(null);
            assertFalse(map.containsKey(TEST_API_KEY), "Client should be deleted");
        } catch (Exception e) {
            fail("Reflection failed: " + e.getMessage());
        }
    }
}
