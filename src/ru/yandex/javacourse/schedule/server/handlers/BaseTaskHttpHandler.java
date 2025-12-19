package ru.yandex.javacourse.schedule.server.handlers;

import com.sun.net.httpserver.HttpExchange;
import ru.yandex.javacourse.schedule.manager.NotFoundException;
import ru.yandex.javacourse.schedule.manager.TaskInterceptsWithOtherException;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class BaseTaskHttpHandler extends BaseHttpHandler {

    protected BaseTaskHttpHandler(TaskManager taskManager) {
        super(taskManager);
    }

    protected <T extends Task> void handlePostRequest(HttpExchange exchange, Consumer<T> addTaskConsumer,
                                                      Consumer<T> updateTaskConsumer, Class<T> taskClass) throws IOException {
        InputStream requestBody = exchange.getRequestBody();
        String jsonString = new String(requestBody.readAllBytes(), StandardCharsets.UTF_8);
        T task = GSON.fromJson(jsonString, taskClass);
        try {
            if (task.getId() == null) {
                addTaskConsumer.accept(task);
                exchange.sendResponseHeaders(201, -1);
            } else {
                updateTaskConsumer.accept(task);
                exchange.sendResponseHeaders(201, -1);
            }
        } catch (TaskInterceptsWithOtherException e) {
            sendHasInterceptions(exchange);
        } catch (NotFoundException e) {
            sendNotFound(exchange);
        }
    }

    protected <T extends Task> void handleGetRequest(HttpExchange exchange, Function<Integer, T> getTaskById, Supplier<List<T>> getAllTasks) throws IOException {
        String[] pathParts = exchange.getRequestURI().getPath().split("/");
        if (pathParts.length == 2) {
            allTasksResponse(exchange, getAllTasks);
        } else if (pathParts.length == 3) {
            taskByIdResponse(exchange, getTaskById);
        } else {
            exchange.sendResponseHeaders(404, -1);
        }
    }

    protected <T extends Task> void taskByIdResponse(HttpExchange exchange, Function<Integer, T> getTaskById) throws IOException {
        try {
            int taskId = getIdFromRequestUri(exchange);
            T taskById = getTaskById.apply(taskId);
            sendText(exchange, GSON.toJson(taskById));
        } catch (NotFoundException | NumberFormatException e) {
            sendNotFound(exchange);
        }
    }

    protected <T extends Task> void allTasksResponse(HttpExchange exchange, Supplier<List<T>> getAllTasks) throws IOException {
        List<T> tasks = getAllTasks.get();
        String tasksJson = GSON.toJson(tasks);
        sendText(exchange, tasksJson);
    }

    protected void handleDeleteRequest(HttpExchange exchange, Consumer<Integer> deleteTaskById) throws IOException {
        int taskId = getIdFromRequestUri(exchange);
        deleteTaskById.accept(taskId);
        exchange.sendResponseHeaders(200, -1);
    }

    protected int getIdFromRequestUri(HttpExchange exchange) {
        String[] pathParts = exchange.getRequestURI().getPath().split("/");
        int idPosition = 2;
        String idString = pathParts[idPosition];
        return Integer.parseInt(idString);
    }
}
