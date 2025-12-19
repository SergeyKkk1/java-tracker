package ru.yandex.javacourse.schedule.manager;

import ru.yandex.javacourse.schedule.tasks.*;

import java.util.*;
import java.util.stream.Collectors;

import static ru.yandex.javacourse.schedule.tasks.TaskStatus.IN_PROGRESS;
import static ru.yandex.javacourse.schedule.tasks.TaskStatus.NEW;
import static ru.yandex.javacourse.schedule.tasks.TaskType.*;

public class InMemoryTaskManager implements TaskManager {

	protected final Map<Integer, Task> tasks = new HashMap<>();
	protected final Map<Integer, Epic> epics = new HashMap<>();
	protected final Map<Integer, Subtask> subtasks = new HashMap<>();
	protected final TreeSet<Task> prioritizedTasks = new TreeSet<>(Comparator.comparing(Task::getStartTime));
	private int generatorId = 0;
	private final HistoryManager historyManager = Managers.getDefaultHistory();


	@Override
	public List<Task> getTasks() {
		return new ArrayList<>(this.tasks.values());
	}

	@Override
	public List<Subtask> getSubtasks() {
		return new ArrayList<>(subtasks.values());
	}

	@Override
	public List<Epic> getEpics() {
		return new ArrayList<>(epics.values());
	}

	@Override
	public List<Subtask> getEpicSubtasks(int epicId) {
		ArrayList<Subtask> tasks = new ArrayList<>();
		Epic epic = epics.get(epicId);
		if (epic == null) {
			throw new NotFoundException("Epic " + epicId + " not found");
		}
		epic.getSubtaskIds().forEach(subtaskId -> tasks.add(subtasks.get(subtaskId)));
		return tasks;
	}

	@Override
	public Task getTask(int id) {
		final Task task = tasks.get(id);
		if (task == null) {
			throw new NotFoundException("Task " + id + " not found");
		}
		historyManager.addTask(task);
		return task;
	}

	@Override
	public Subtask getSubtask(int id) {
		final Subtask subtask = subtasks.get(id);
		if (subtask == null) {
			throw new NotFoundException("Subtask " + id + " not found");
		}
		historyManager.addTask(subtask);
		return subtask;
	}

	@Override
	public Epic getEpic(int id) {
		final Epic epic = epics.get(id);
		if (epic == null) {
			throw new NotFoundException("Epic " + id + " not found");
		}
		historyManager.addTask(epic);
		return epic;
	}

	@Override
	public Integer addNewTask(Task task) {
		if (isTaskNotInterceptsWithOther(task)) {
			final int id = ++generatorId;
			task.setId(id);
			tasks.put(id, task);
			addToPriorityTask(task);
			return id;
		}
		throw new TaskInterceptsWithOtherException(String.format("Task duration from %s to %s intercepts with already existing",
				task.getStartTime(), task.getEndTime()));
	}

	private void addToPriorityTask(Task task) {
		if (task.getStartTime() != null) {
			prioritizedTasks.add(task);
		}
	}

	@Override
	public Integer addNewEpic(Epic epic) {
		if (isTaskNotInterceptsWithOther(epic)) {
			final int id = ++generatorId;
			epic.setId(id);
			epics.put(id, epic);
			return id;
		}
		throw new TaskInterceptsWithOtherException(String.format("Task duration from %s to %s intercepts with already existing",
				epic.getStartTime(), epic.getEndTime()));
	}

	@Override
	public Integer addNewSubtask(Subtask subtask) {
		if (isTaskNotInterceptsWithOther(subtask)) {
			final int epicId = subtask.getEpicId();
			Epic epic = epics.get(epicId);
			if (epic == null) {
				return null;
			}
			final int id = ++generatorId;
			subtask.setId(id);
			subtasks.put(id, subtask);
			addToPriorityTask(subtask);
			epic.addSubtask(subtask);
			updateEpicStatus(epicId);
			return id;
		}
		throw new TaskInterceptsWithOtherException(String.format("Task duration from %s to %s intercepts with already existing",
				subtask.getStartTime(), subtask.getEndTime()));
	}

	@Override
	public void updateTask(Task task) {
		if (isTaskNotInterceptsWithOther(task)) {
			final int id = task.getId();
			final Task savedTask = tasks.get(id);
			if (savedTask == null) {
				throw new NotFoundException("Task " + id + " not found");
			}
			tasks.put(id, task);
		} else {
			throw new TaskInterceptsWithOtherException(String.format("Task duration from %s to %s intercepts with already existing",
					task.getStartTime(), task.getEndTime()));
		}
	}

	@Override
	public void updateEpic(Epic epic) {
		if (isTaskNotInterceptsWithOther(epic)) {
			final Epic savedEpic = epics.get(epic.getId());
			if (savedEpic == null) {
				throw new NotFoundException("Epic " + epic.getId() + " not found");
			}
			savedEpic.setName(epic.getName());
			savedEpic.setDescription(epic.getDescription());
		} else {
			throw new TaskInterceptsWithOtherException(String.format("Task duration from %s to %s intercepts with already existing",
					epic.getStartTime(), epic.getEndTime()));
		}
	}

	@Override
	public void updateSubtask(Subtask subtask) {
		if (isTaskNotInterceptsWithOther(subtask)) {
			final int id = subtask.getId();
			final int epicId = subtask.getEpicId();
			final Subtask savedSubtask = subtasks.get(id);
			if (savedSubtask == null) {
				throw new NotFoundException("Subtask " + id + " not found");
			}
			final Epic epic = epics.get(epicId);
			if (epic == null) {
				return;
			}
			subtasks.put(id, subtask);
			updateEpicStatus(epicId);
		} else {
			throw new TaskInterceptsWithOtherException(String.format("Task duration from %s to %s intercepts with already existing",
					subtask.getStartTime(), subtask.getEndTime()));
		}
	}

	@Override
	public void deleteTask(int id) {
		Task task = tasks.remove(id);
		prioritizedTasks.remove(task);
		historyManager.remove(id);
	}

	@Override
	public void deleteEpic(int id) {
		final Epic epic = epics.remove(id);
		historyManager.remove(id);
		for (Integer subtaskId : epic.getSubtaskIds()) {
			Subtask subtask = subtasks.remove(subtaskId);
			prioritizedTasks.remove(subtask);
			historyManager.remove(subtaskId);
		}
	}

	@Override
	public void deleteSubtask(int id) {
		Subtask subtask = subtasks.remove(id);
		prioritizedTasks.remove(subtask);
		historyManager.remove(id);
		if (subtask == null) {
			return;
		}
		Epic epic = epics.get(subtask.getEpicId());
		epic.removeSubtask(id);
		updateEpicStatus(epic.getId());
	}

	@Override
	public void deleteTasks() {
		tasks.clear();
		historyManager.removeAll();
		Set<Task> tasksToRemove = prioritizedTasks.stream()
				.filter(task -> task.getType() == TASK)
				.collect(Collectors.toSet());
		prioritizedTasks.removeAll(tasksToRemove);
	}

	@Override
	public void deleteSubtasks() {
		for (Epic epic : epics.values()) {
			Set<Integer> subtaskIds = new HashSet<>(epic.getSubtaskIds());
			historyManager.removeAll(subtaskIds);
			epic.cleanSubtaskIds();
			updateEpicStatus(epic.getId());
		}
		subtasks.clear();
		Set<Task> subtasksToRemove = prioritizedTasks.stream()
				.filter(task -> task.getType() == SUBTASK)
				.collect(Collectors.toSet());
		prioritizedTasks.removeAll(subtasksToRemove);
	}

	@Override
	public void deleteEpics() {
		historyManager.removeAll(epics.keySet());
		historyManager.removeAll(subtasks.keySet());
		epics.clear();
		subtasks.clear();
		Set<Task> subtasksToRemove = prioritizedTasks.stream()
				.filter(task -> task.getType() == SUBTASK)
				.collect(Collectors.toSet());
		prioritizedTasks.removeAll(subtasksToRemove);
	}

	@Override
	public List<Task> getHistory() {
		return historyManager.getHistory();
	}

	@Override
	public List<Task> getPrioritizedTasks() {
		return new ArrayList<>(prioritizedTasks);
	}

	private void updateEpicStatus(int epicId) {
		Epic epic = epics.get(epicId);
		List<Integer> subs = epic.getSubtaskIds();
		if (subs.isEmpty()) {
			epic.setStatus(NEW);
			return;
		}
		TaskStatus status = null;
		for (int id : subs) {
			final Subtask subtask = subtasks.get(id);
			if (status == null) {
				status = subtask.getStatus();
				continue;
			}

			if (status == subtask.getStatus()
					&& status != IN_PROGRESS) {
				continue;
			}
			epic.setStatus(IN_PROGRESS);
			return;
		}
		epic.setStatus(status);
	}

	private boolean isTaskNotInterceptsWithOther(Task checkedTask) {
		if (checkedTask.getStartTime() != null && checkedTask.getDuration() != null) {
			return prioritizedTasks.stream()
					.filter(task -> checkedTask.getId() == null || !task.getId().equals(checkedTask.getId()))
					.filter(task -> task.getType() != TaskType.EPIC)
					.noneMatch(task -> (checkedTask.getStartTime().isBefore(task.getEndTime()) && checkedTask.getStartTime().isAfter(task.getStartTime()))
					|| (checkedTask.getEndTime().isBefore(task.getEndTime()) && checkedTask.getEndTime().isAfter(task.getStartTime()))
					|| (checkedTask.getStartTime().isBefore(task.getStartTime()) && checkedTask.getEndTime().isAfter(task.getEndTime())));
		} else {
			return true;
		}
	}
}
