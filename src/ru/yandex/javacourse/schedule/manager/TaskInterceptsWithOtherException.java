package ru.yandex.javacourse.schedule.manager;

public class TaskInterceptsWithOtherException extends RuntimeException {
    public TaskInterceptsWithOtherException(String message) {
        super(message);
    }
}
