package ru.yandex.javacourse.schedule.server;

import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.yandex.javacourse.schedule.manager.Managers;
import ru.yandex.javacourse.schedule.manager.NotFoundException;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.lang.reflect.Type;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static ru.yandex.javacourse.schedule.tasks.TaskStatus.*;
import static ru.yandex.javacourse.schedule.tasks.TaskType.TASK;

public class HttpTaskServerTasksTest extends BaseServerTest {
    private HttpTaskServer taskServer;
    private static final LocalDateTime TEST_DATE_TIME = LocalDateTime.of(2025, 1, 1, 12, 0);

    @BeforeEach
    public void setUp() {
        taskServer = new HttpTaskServer(Managers.getDefault());
        taskServer.start();
    }

    @AfterEach
    public void tearDown() {
        taskServer.stop();
    }

    @Test
    public void testTaskCreation() {
        Task task = new Task("Int test", "Test description", NEW, TASK, Duration.ofDays(5L), TEST_DATE_TIME);
        String jsonTask = GSON.toJson(task);

        HttpResponse<String> response = post("/tasks", jsonTask);

        assertEquals(201, response.statusCode());
        List<Task> actualTasks = taskServer.taskManager.getTasks();
        assertEquals(1, actualTasks.size());
        task.setId(actualTasks.getFirst().getId());
        assertEquals(task, actualTasks.getFirst());
    }

    @Test
    public void testGetAllTasks() {
        List<Task> tasks = createTasks();
        tasks.forEach(task -> taskServer.taskManager.addNewTask(task));

        HttpResponse<String> response = get("/tasks");

        assertEquals(200, response.statusCode());
        Type taskListType = new TypeToken<List<Task>>(){}.getType();
        List<Task> actualTasks = GSON.fromJson(response.body(), taskListType);
        List<Task> expectedTasks = taskServer.taskManager.getTasks();
        assertEquals(4, actualTasks.size());
        assertEquals(actualTasks, expectedTasks);
    }

    @Test
    public void testGetTaskById() {
        List<Task> tasks = createTasks();
        tasks.forEach(task -> taskServer.taskManager.addNewTask(task));

        HttpResponse<String> response = get("/tasks/1");

        assertEquals(200, response.statusCode());
        Task actualTask = GSON.fromJson(response.body(), Task.class);
        Task expectedTask = taskServer.taskManager.getTask(1);
        assertEquals(actualTask, expectedTask);
    }

    @Test
    public void testDeleteTaskById() {
        List<Task> tasks = createTasks();
        tasks.forEach(task -> taskServer.taskManager.addNewTask(task));

        HttpResponse<String> response = delete("/tasks/1");

        assertEquals(200, response.statusCode());
        assertThrows(NotFoundException.class, () -> taskServer.taskManager.getTask(1));
        List<Task> remainingTasks = taskServer.taskManager.getTasks();
        assertEquals(3, remainingTasks.size());
    }

    @Test
    public void testUpdateTask() {
        List<Task> tasks = createTasks();
        tasks.forEach(task -> taskServer.taskManager.addNewTask(task));
        Task task = taskServer.taskManager.getTasks().getFirst();
        task.setDescription("Updated description");
        String jsonTask = GSON.toJson(task);

        HttpResponse<String> response = post("/tasks/1", jsonTask);

        assertEquals(201, response.statusCode());
        List<Task> actualTasks = taskServer.taskManager.getTasks();
        assertEquals(4, actualTasks.size());
        Task updatedTask = actualTasks.getFirst();
        assertEquals(task.getDescription(), updatedTask.getDescription());
    }

    @ParameterizedTest
    @ValueSource(strings = {"999", "wrong-path"})
    public void testNotFoundTask(String id) {
        List<Task> tasks = createTasks();
        tasks.forEach(task -> taskServer.taskManager.addNewTask(task));

        HttpResponse<String> response = get(String.format("/tasks/%s", id));

        assertEquals(404, response.statusCode());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void testTaskIntercepts(Boolean isUpdate) {
        List<Task> tasks = createTasks();
        tasks.forEach(task -> taskServer.taskManager.addNewTask(task));
        Task task = new Task("Int test 5", "Test description 5", NEW, TASK, Duration.ofDays(5L), TEST_DATE_TIME);
        if (isUpdate) {
            task = taskServer.taskManager.getTasks().getFirst();
            task.setStartTime(TEST_DATE_TIME);
            task.setDuration(Duration.ofDays(5L));
            task.setDescription("Updated description");
        }
        String jsonTask = GSON.toJson(task);

        HttpResponse<String> response = post(String.format("/tasks/%s", task.getId()), jsonTask);

        assertEquals(406, response.statusCode());
    }

    private List<Task> createTasks() {
        Task task1 = new Task("Int test1", "Test description1", NEW, TASK, Duration.ofDays(1L), TEST_DATE_TIME);
        Task task2 = new Task("Int test2", "Test description2", NEW, TASK, Duration.ofDays(1L), TEST_DATE_TIME.plusDays(2));
        Task task3 = new Task("Int test3", "Test description3", NEW, TASK, Duration.ofDays(1L), TEST_DATE_TIME.plusDays(4));
        Task task4 = new Task("Int test4", "Test description4", NEW, TASK, Duration.ofDays(1L), TEST_DATE_TIME.plusDays(6));
        return List.of(task1, task2, task3, task4);
    }
}
