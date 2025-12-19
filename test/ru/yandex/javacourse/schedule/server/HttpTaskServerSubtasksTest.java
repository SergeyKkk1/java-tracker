package ru.yandex.javacourse.schedule.server;

import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.yandex.javacourse.schedule.manager.Managers;
import ru.yandex.javacourse.schedule.manager.NotFoundException;
import ru.yandex.javacourse.schedule.tasks.Epic;
import ru.yandex.javacourse.schedule.tasks.Subtask;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.lang.reflect.Type;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static ru.yandex.javacourse.schedule.tasks.TaskStatus.NEW;

public class HttpTaskServerSubtasksTest extends BaseServerTest {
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
    public void testSubtaskCreation() {
        Epic epic = new Epic("Int test", "Test description");
        Integer epicId = taskServer.taskManager.addNewEpic(epic);
        Subtask subtask = new Subtask("Int test sub", "Test description sub", NEW, epicId, Duration.ofDays(5L), TEST_DATE_TIME);
        String jsonSubtask = GSON.toJson(subtask);

        HttpResponse<String> response = post("/subtasks", jsonSubtask);

        assertEquals(201, response.statusCode());
        List<Subtask> actualSubtasks = taskServer.taskManager.getEpicSubtasks(epicId);
        assertEquals(1, actualSubtasks.size());
        subtask.setId(actualSubtasks.getFirst().getId());
        assertEquals(subtask, actualSubtasks.getFirst());
    }

    @Test
    public void testGetAllSubtasks() {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));

        HttpResponse<String> response = get("/subtasks");

        assertEquals(200, response.statusCode());
        Type subtaskListType = new TypeToken<List<Subtask>>(){}.getType();
        List<Subtask> actualSubtasks = GSON.fromJson(response.body(), subtaskListType);
        List<Subtask> expectedSubtasks = taskServer.taskManager.getSubtasks();
        assertEquals(4, actualSubtasks.size());
        assertEquals(actualSubtasks, expectedSubtasks);
    }

    @Test
    public void testGetSubtaskById() {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));

        HttpResponse<String> response = get("/subtasks/2");

        assertEquals(200, response.statusCode());
        Subtask actualSubtask = GSON.fromJson(response.body(), Subtask.class);
        Subtask expectedSubtask = taskServer.taskManager.getSubtask(2);
        assertEquals(actualSubtask, expectedSubtask);
    }

    @Test
    public void testDeleteSubtaskById() {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));

        HttpResponse<String> response = delete("/subtasks/2");

        assertEquals(200, response.statusCode());
        assertThrows(NotFoundException.class, () -> taskServer.taskManager.getSubtask(2));
        List<Subtask> remainingSubtasks = taskServer.taskManager.getSubtasks();
        assertEquals(3, remainingSubtasks.size());
    }

    @Test
    public void testUpdateSubtask() {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));
        Subtask subtask = taskServer.taskManager.getSubtasks().getFirst();
        subtask.setDescription("Updated description");
        String jsonSubtask = GSON.toJson(subtask);

        HttpResponse<String> response = post("/subtasks/2", jsonSubtask);

        assertEquals(201, response.statusCode());
        List<Subtask> actualSubtasks = taskServer.taskManager.getSubtasks();
        assertEquals(4, actualSubtasks.size());
        Task updatedSubtask = actualSubtasks.getFirst();
        assertEquals(subtask.getDescription(), updatedSubtask.getDescription());
    }

    @ParameterizedTest
    @ValueSource(strings = {"999", "wrong-path"})
    public void testNotFoundSubtask(String id) {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));

        HttpResponse<String> response = get(String.format("/subtasks/%s", id));

        assertEquals(404, response.statusCode());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void testSubtaskIntercepts(Boolean isUpdate) {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));
        Subtask subtask = new Subtask("Int test 5", "Test description 5", NEW, subtasks.getFirst().getEpicId(),
                Duration.ofDays(5L), TEST_DATE_TIME);
        if (isUpdate) {
            subtask = taskServer.taskManager.getSubtasks().getFirst();
            subtask.setStartTime(TEST_DATE_TIME);
            subtask.setDuration(Duration.ofDays(5L));
            subtask.setDescription("Updated description");
        }
        String jsonTask = GSON.toJson(subtask);

        HttpResponse<String> response = post(String.format("/subtasks/%s", subtask.getId()), jsonTask);

        assertEquals(406, response.statusCode());
    }

    private List<Subtask> createSubtasks() {
        Epic epic = new Epic("Int test", "Test description");
        Integer epicId = taskServer.taskManager.addNewEpic(epic);
        Subtask task1 = new Subtask("Int test1", "Test description1", NEW, epicId, Duration.ofDays(1L), TEST_DATE_TIME);
        Subtask task2 = new Subtask("Int test2", "Test description2", NEW, epicId, Duration.ofDays(1L), TEST_DATE_TIME.plusDays(2));
        Subtask task3 = new Subtask("Int test3", "Test description3", NEW, epicId, Duration.ofDays(1L), TEST_DATE_TIME.plusDays(4));
        Subtask task4 = new Subtask("Int test4", "Test description4", NEW, epicId, Duration.ofDays(1L), TEST_DATE_TIME.plusDays(6));
        return List.of(task1, task2, task3, task4);
    }
}
