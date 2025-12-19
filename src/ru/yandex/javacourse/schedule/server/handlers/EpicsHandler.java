package ru.yandex.javacourse.schedule.server.handlers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ru.yandex.javacourse.schedule.manager.NotFoundException;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.tasks.Epic;
import ru.yandex.javacourse.schedule.tasks.Subtask;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.io.IOException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public class EpicsHandler extends BaseTaskHttpHandler implements HttpHandler {

    public EpicsHandler(TaskManager taskManager) {
        super(taskManager);
    }

    @Override
    protected void handleRequest(HttpExchange exchange, String requestMethod) throws IOException {
        switch (requestMethod) {
            case "GET" -> handleGetRequest(exchange, taskManager::getEpic, taskManager::getEpics);
            case "POST" -> handlePostRequest(exchange, taskManager::addNewEpic, taskManager::updateEpic, Epic.class);
            case "DELETE" -> handleDeleteRequest(exchange, taskManager::deleteEpic);
            default -> exchange.sendResponseHeaders(404, -1);
        }
    }

    @Override
    protected <T extends Task> void handleGetRequest(HttpExchange exchange, Function<Integer, T> getTaskById,
                                                     Supplier<List<T>> getAllTasks) throws IOException {
        String[] pathParts = exchange.getRequestURI().getPath().split("/");
        if (pathParts.length == 2) {
            allTasksResponse(exchange, getAllTasks);
        } else if (pathParts.length == 3) {
            taskByIdResponse(exchange, getTaskById);
        } else if (pathParts.length == 4 && pathParts[3].equals("subtasks")) {
            getEpicSubtasks(exchange);
        }
    }

    private void getEpicSubtasks(HttpExchange exchange) throws IOException {
        try {
            int epicId = getIdFromRequestUri(exchange);
            List<Subtask> subtasks = taskManager.getEpicSubtasks(epicId);
            sendText(exchange, GSON.toJson(subtasks));
        } catch (NotFoundException | NumberFormatException e) {
            sendNotFound(exchange);
        }
    }
}
