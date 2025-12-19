package ru.yandex.javacourse.schedule.server.handlers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.io.IOException;

public class TasksHandler extends BaseTaskHttpHandler implements HttpHandler {

    public TasksHandler(TaskManager taskManager) {
        super(taskManager);
    }

    @Override
    protected void handleRequest(HttpExchange exchange, String requestMethod) throws IOException {
        switch (requestMethod) {
            case "GET" -> handleGetRequest(exchange, taskManager::getTask, taskManager::getTasks);
            case "POST" -> handlePostRequest(exchange, taskManager::addNewTask, taskManager::updateTask, Task.class);
            case "DELETE" -> handleDeleteRequest(exchange, taskManager::deleteTask);
            default -> exchange.sendResponseHeaders(404, -1);
        }
    }
}
