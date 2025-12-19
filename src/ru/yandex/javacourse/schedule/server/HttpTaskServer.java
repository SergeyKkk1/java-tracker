package ru.yandex.javacourse.schedule.server;

import com.sun.net.httpserver.HttpServer;
import ru.yandex.javacourse.schedule.manager.Managers;
import ru.yandex.javacourse.schedule.manager.TaskManager;
import ru.yandex.javacourse.schedule.server.handlers.EpicsHandler;
import ru.yandex.javacourse.schedule.server.handlers.HistoryHandler;
import ru.yandex.javacourse.schedule.server.handlers.PrioritizedTasksHandler;
import ru.yandex.javacourse.schedule.server.handlers.SubtasksHandler;
import ru.yandex.javacourse.schedule.server.handlers.TasksHandler;

import java.net.InetSocketAddress;

public class HttpTaskServer {
    private static final int PORT = 8080;
    private HttpServer server;
    public final TaskManager taskManager;

    public HttpTaskServer(TaskManager taskManager) {
        this.taskManager = taskManager;
    }

    public static void main(String[] args) {
        HttpTaskServer taskServer = new HttpTaskServer(Managers.getDefault());
        taskServer.start();

        taskServer.stop();
    }

    public  void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(PORT), 0);
            server.createContext("/tasks", new TasksHandler(taskManager));
            server.createContext("/subtasks", new SubtasksHandler(taskManager));
            server.createContext("/epics", new EpicsHandler(taskManager));
            server.createContext("/history", new HistoryHandler(taskManager));
            server.createContext("/prioritized", new PrioritizedTasksHandler(taskManager));
            server.start();
        } catch (Exception e) {
            System.err.println("Failed to start server: " + e.getMessage());
            throw new RuntimeException("Server initialization failed", e);
        }
    }

    public void stop() {
        server.stop(0);
    }
}
