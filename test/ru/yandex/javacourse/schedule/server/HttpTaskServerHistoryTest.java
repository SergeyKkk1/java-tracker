package ru.yandex.javacourse.schedule.server;

import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.javacourse.schedule.manager.Managers;
import ru.yandex.javacourse.schedule.tasks.Epic;
import ru.yandex.javacourse.schedule.tasks.Subtask;
import ru.yandex.javacourse.schedule.tasks.Task;

import java.lang.reflect.Type;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static ru.yandex.javacourse.schedule.tasks.TaskStatus.NEW;

public class HttpTaskServerHistoryTest extends BaseServerTest {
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
    public void testGetHistory() {
        List<Subtask> subtasks = createSubtasks();
        subtasks.forEach(subtask -> taskServer.taskManager.addNewSubtask(subtask));
        List<Subtask> reversedSubtasks = taskServer.taskManager.getSubtasks().reversed();
        reversedSubtasks.forEach(subtask -> taskServer.taskManager.getSubtask(subtask.getId()));

        HttpResponse<String> response = get("/history");

        assertEquals(200, response.statusCode());
        Type taskListType = new TypeToken<List<Task>>(){}.getType();
        List<Task> actualHistory = GSON.fromJson(response.body(), taskListType);
        List<Integer> expectedHistoricTaskIds = taskServer.taskManager.getHistory().stream().map(Task::getId).collect(Collectors.toList());
        assertEquals(4, actualHistory.size());
        List<Integer> actualHistoricTaskIds = actualHistory.stream().map(Task::getId).toList();
        assertEquals(actualHistoricTaskIds, expectedHistoricTaskIds);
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
