package ru.yandex.javacourse.schedule.server.handlers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.server.adapters.DurationAdapter;
import ru.yandex.javacourse.schedule.server.adapters.LocalDateTimeAdapter;

import java.io.IOException;
import java.io.OutputStream;
import java.time.Duration;
import java.time.LocalDateTime;

public abstract class BaseHttpHandler implements HttpHandler {
    protected final TaskManager taskManager;
    protected static final Gson GSON = getGson();

    private static Gson getGson() {
        return new GsonBuilder()
                .registerTypeAdapter(Duration.class, new DurationAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .create();
    }

    public BaseHttpHandler(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String requestMethod = exchange.getRequestMethod();

        try {
            handleRequest(exchange, requestMethod);
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
            e.printStackTrace();
            exchange.sendResponseHeaders(500, -1);
        }
    }

    protected abstract void handleRequest(HttpExchange exchange, String requestMethod) throws IOException;

    protected void sendText(HttpExchange exchange, String responseText) throws IOException {
        exchange.sendResponseHeaders(200, responseText.getBytes().length);
        exchange.getResponseHeaders().add("Content-Type", "application/json;charset=utf-8");
        OutputStream os = exchange.getResponseBody();
        os.write(responseText.getBytes());
        os.close();
    }

    protected void sendNotFound(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(404, -1);
    }

    protected void sendHasInterceptions(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(406, -1);
    }
}
