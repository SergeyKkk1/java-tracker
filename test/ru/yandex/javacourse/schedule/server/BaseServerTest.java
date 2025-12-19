package ru.yandex.javacourse.schedule.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import ru.yandex.javacourse.schedule.server.adapters.DurationAdapter;
import ru.yandex.javacourse.schedule.server.adapters.LocalDateTimeAdapter;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;

public abstract class BaseServerTest {
    protected static final Gson GSON = getGson();

    protected static final HttpClient CLIENT = HttpClient.newHttpClient();

    protected HttpResponse<String> post(String path, String body) {
        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(String.format("http://localhost:8080%s", path)))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        try {
            return CLIENT.send(postRequest, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    protected HttpResponse<String> get(String path) {
        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(String.format("http://localhost:8080%s", path)))
                .header("Content-Type", "application/json")
                .GET()
                .build();

        try {
            return CLIENT.send(postRequest, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    protected HttpResponse<String> delete(String path) {
        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(String.format("http://localhost:8080%s", path)))
                .header("Content-Type", "application/json")
                .DELETE()
                .build();

        try {
            return CLIENT.send(postRequest, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static Gson getGson() {
        return new GsonBuilder()
                .registerTypeAdapter(Duration.class, new DurationAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .create();
    }
}
