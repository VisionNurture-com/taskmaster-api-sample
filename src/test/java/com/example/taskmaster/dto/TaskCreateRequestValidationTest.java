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

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// 004: @UniqueTitle が注入を伴うバリデータを指すようになったため、
// Validation.buildDefaultValidatorFactory() では HV000064 で組み立てられない。
// Spring に組み立てさせた Validator を使う。
@WebMvcTest(TaskController.class)
class TaskCreateRequestValidationTest {

    @Autowired
    private Validator validator;

    @MockitoBean
    private TaskRepository taskRepository;   // 重複判定は既定の false のまま使う

    @MockitoBean
    private TaskService taskService;

    @Test
    @DisplayName("有効なリクエストではバリデーション違反が0件")
    void should_haveNoViolations_when_validRequest() {
        TaskCreateRequest request = new TaskCreateRequest(
            "有効なタスク", "説明", TaskPriority.MEDIUM,
            LocalDate.of(2026, 5, 1)
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("タイトルがnullの場合、バリデーション違反が1件")
    void should_haveViolation_when_titleIsNull() {
        TaskCreateRequest request = new TaskCreateRequest(
            null, null, null, null
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getMessage())
            .isEqualTo("タイトルは必須です");
    }

    @Test
    @DisplayName("タイトルが101文字の場合、@Size違反が検出される")
    void should_haveViolation_when_titleTooLong() {
        TaskCreateRequest request = new TaskCreateRequest(
            "あ".repeat(101), null, null, null
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations)
            .anyMatch(v -> v.getMessage().equals(
                "タイトルは100文字以内で入力してください"));
    }

    @Test
    @DisplayName("優先度HIGHで期限なしの場合、dueDate に違反が2件付く")
    void should_haveTwoViolations_when_highPriorityWithoutDueDate() {
        TaskCreateRequest request = new TaskCreateRequest(
            "緊急", null, TaskPriority.HIGH, null
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations).hasSize(2);
        assertThat(violations)
            .allMatch(v -> v.getPropertyPath().toString().equals("dueDate"));
    }

    @Test
    @DisplayName("優先度HIGHで期限ありの場合、バリデーション違反が0件")
    void should_haveNoViolations_when_highPriorityWithDueDate() {
        TaskCreateRequest request = new TaskCreateRequest(
            "緊急", null, TaskPriority.HIGH,
            LocalDate.of(2026, 5, 1)
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations).isEmpty();
    }
}
