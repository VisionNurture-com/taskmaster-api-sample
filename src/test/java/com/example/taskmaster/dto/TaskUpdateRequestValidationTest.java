package com.example.taskmaster.dto;

import com.example.taskmaster.controller.TaskController;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.service.TaskService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// 004 sec07: 同じ HighPriorityDueDateValidator が更新側にも効くことを確かめる。
@WebMvcTest(TaskController.class)
class TaskUpdateRequestValidationTest {

    @Autowired
    private Validator validator;

    @MockitoBean
    private TaskRepository taskRepository;

    @MockitoBean
    private TaskService taskService;

    @Test
    @DisplayName("更新側でも優先度HIGHで期限なしなら、dueDate に違反が2件付く")
    void should_haveTwoViolations_when_updateWithHighPriorityWithoutDueDate() {
        TaskUpdateRequest request = new TaskUpdateRequest(
            "緊急", null, null, TaskPriority.HIGH, null
        );

        Set<ConstraintViolation<TaskUpdateRequest>> violations =
            validator.validate(request);

        assertThat(violations).hasSize(2);
        assertThat(violations)
            .allMatch(v -> v.getPropertyPath().toString().equals("dueDate"));
    }
}
