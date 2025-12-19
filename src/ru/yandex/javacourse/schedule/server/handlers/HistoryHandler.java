package ru.yandex.javacourse.schedule.server.handlers;

import com.sun.net.httpserver.HttpExchange;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.io.IOException;
import java.util.List;

public class HistoryHandler extends BaseHttpHandler {
    public HistoryHandler(TaskManager taskManager) {
        super(taskManager);
    }

    @Override
    protected void handleRequest(HttpExchange exchange, String requestMethod) throws IOException {
        if (requestMethod.equals("GET")) {
            handleGetRequest(exchange);
        } else {
            exchange.sendResponseHeaders(404, -1);
        }
    }

    private void handleGetRequest(HttpExchange exchange) throws IOException {
        String[] pathParts = exchange.getRequestURI().getPath().split("/");
        if (pathParts.length == 2) {
            List<Task> history = taskManager.getHistory();
            sendText(exchange, GSON.toJson(history));
        } else  {
            exchange.sendResponseHeaders(404, -1);
        }
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        super.handle(exchange);
    }
}
