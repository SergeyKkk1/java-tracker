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

public class HttpTaskServerEpicsTest extends BaseServerTest {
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
    public void testEpicCreation() {
        Epic epic = new Epic("Int test", "Test description");
        String jsonEpic = GSON.toJson(epic);

        HttpResponse<String> response = post("/epics", jsonEpic);

        assertEquals(201, response.statusCode());
        List<Epic> actualEpics = taskServer.taskManager.getEpics();
        assertEquals(1, actualEpics.size());
        epic.setId(actualEpics.getFirst().getId());
        assertEquals(epic, actualEpics.getFirst());
    }

    @Test
    public void testGetAllEpics() {
        List<Epic> epics = createEpics();
        epics.forEach(epic -> taskServer.taskManager.addNewEpic(epic));

        HttpResponse<String> response = get("/epics");

        assertEquals(200, response.statusCode());
        Type epicListType = new TypeToken<List<Epic>>(){}.getType();
        List<Task> actualEpics = GSON.fromJson(response.body(), epicListType);
        List<Epic> expectedEpics = taskServer.taskManager.getEpics();
        assertEquals(4, actualEpics.size());
        assertEquals(actualEpics, expectedEpics);
    }

    @Test
    public void testGetEpicById() {
        List<Epic> epics = createEpics();
        epics.forEach(epic -> taskServer.taskManager.addNewEpic(epic));

        HttpResponse<String> response = get("/epics/1");

        assertEquals(200, response.statusCode());
        Epic actualEpic = GSON.fromJson(response.body(), Epic.class);
        Epic expectedEpic = taskServer.taskManager.getEpic(1);
        assertEquals(actualEpic, expectedEpic);
    }

    @Test
    public void testDeleteEpicById() {
        List<Epic> epics = createEpics();
        epics.forEach(epic -> taskServer.taskManager.addNewEpic(epic));

        HttpResponse<String> response = delete("/epics/1");

        assertEquals(200, response.statusCode());
        assertThrows(NotFoundException.class, () -> taskServer.taskManager.getEpic(1));
        List<Epic> remainingEpics = taskServer.taskManager.getEpics();
        assertEquals(3, remainingEpics.size());
    }

    @Test
    public void testUpdateEpic() {
        List<Epic> epics = createEpics();
        epics.forEach(epic -> taskServer.taskManager.addNewEpic(epic));
        Epic epic = taskServer.taskManager.getEpics().getFirst();
        epic.setDescription("Updated description");
        String jsonEpic = GSON.toJson(epic);

        HttpResponse<String> response = post("/epics/1", jsonEpic);

        assertEquals(201, response.statusCode());
        List<Epic> actualEpics = taskServer.taskManager.getEpics();
        assertEquals(4, actualEpics.size());
        Epic updatedEpics = actualEpics.getFirst();
        assertEquals(epic.getDescription(), updatedEpics.getDescription());
    }

    @ParameterizedTest
    @ValueSource(strings = {"999", "wrong-path"})
    public void testNotFoundEpic(String id) {
        List<Epic> epics = createEpics();
        epics.forEach(epic -> taskServer.taskManager.addNewEpic(epic));

        HttpResponse<String> response = get(String.format("/epics/%s", id));

        assertEquals(404, response.statusCode());
    }

    @Test
    public void testGetEpicSubtasks() {
        Epic epic = new Epic("Int test", "Test description");
        taskServer.taskManager.addNewEpic(epic);
        Epic createdEpic = taskServer.taskManager.getEpic(1);
        Subtask subtask1 = new Subtask("Int test1", "Test description1", NEW, createdEpic.getId(), Duration.ofDays(1L), TEST_DATE_TIME);
        Subtask subtask2 = new Subtask("Int test2", "Test description2", NEW, createdEpic.getId(), Duration.ofDays(1L), TEST_DATE_TIME.plusDays(2));
        taskServer.taskManager.addNewSubtask(subtask1);
        taskServer.taskManager.addNewSubtask(subtask2);

        HttpResponse<String> response = get("/epics/1/subtasks");

        assertEquals(200, response.statusCode());
        List<Subtask> actualEpicSubtasks = taskServer.taskManager.getEpicSubtasks(createdEpic.getId());
        assertEquals(2, actualEpicSubtasks.size());
        assertEquals(List.of(subtask1, subtask2), actualEpicSubtasks);
    }

    private List<Epic> createEpics() {
        Epic epic1 = new Epic("Int test1", "Test description1");
        Epic epic2 = new Epic("Int test2", "Test description2");
        Epic epic3 = new Epic("Int test3", "Test description3");
        Epic epic4 = new Epic("Int test4", "Test description4");
        return List.of(epic1, epic2, epic3, epic4);
    }
}
