package ru.yandex.javacourse.schedule.server.handlers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.tasks.Subtask;

import java.io.IOException;

public class SubtasksHandler extends BaseTaskHttpHandler implements HttpHandler {
    public SubtasksHandler(TaskManager taskManager) {
        super(taskManager);
    }

    @Override
    protected void handleRequest(HttpExchange exchange, String requestMethod) throws IOException {
        switch (requestMethod) {
            case "GET" -> handleGetRequest(exchange, taskManager::getSubtask, taskManager::getSubtasks);
            case "POST" -> handlePostRequest(exchange, taskManager::addNewSubtask, taskManager::updateSubtask, Subtask.class);
            case "DELETE" -> handleDeleteRequest(exchange, taskManager::deleteSubtask);
            default -> exchange.sendResponseHeaders(404, -1);
        }
    }
}
