#  Weather SDK (Java)

A simple Java SDK for easy access to the [OpenWeatherMap API](https://openweathermap.org/api).  
It allows developers to retrieve current weather data for a specified city, with built-in caching and two operating modes — **on-demand** and **polling**.

---

##  Features

- Retrieve current weather data by city name
- Two operation modes:
    - **ON_DEMAND** — fetches data from the API only when requested
    - **POLLING** — periodically updates cached weather data in the background
- Caching for up to **10 cities** (data remains valid for **10 minutes**)
- Error handling (invalid API key, unknown city, network errors, etc.)
- Thread-safe implementation
- Prevents creation of multiple clients with the same API key
- Ability to remove a client instance (`deleteInstance`)

---

##  System Requirements

- Java 17+
- Maven

---

##  Installation

1. Make sure **Java 17+** and **Maven** are installed.
2. Add the dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>org.example</groupId>
    <artifactId>weathers_sdk</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
