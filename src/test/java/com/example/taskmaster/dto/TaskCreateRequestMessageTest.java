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

@WebMvcTest(TaskController.class)
class TaskCreateRequestMessageTest {

    @Autowired
    private Validator validator;

    @MockitoBean
    private TaskRepository taskRepository;   // 重複判定は既定の false のまま使う

    @MockitoBean
    private TaskService taskService;

    @Test
    @DisplayName("HIGH で期限なしのとき、件数・対象フィールド・文字列が固定される")
    void should_fixCountAndPathAndMessage_when_highPriorityWithoutDueDate() {
        TaskCreateRequest request = new TaskCreateRequest(
            "緊急", null, TaskPriority.HIGH, null
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        // 1. 件数
        assertThat(violations).hasSize(2);
        // 2. 対象フィールド
        assertThat(violations)
            .allMatch(v -> v.getPropertyPath().toString().equals("dueDate"));
        // 3. メッセージ文字列
        assertThat(violations)
            .extracting(ConstraintViolation::getMessage)
            .containsExactlyInAnyOrder(
                "優先度がHIGHの場合、期限の設定は必須です",
                "期限は本日以降の日付で指定してください");
    }

    @Test
    @DisplayName("メッセージがキーのまま返っていない")
    void should_resolveMessage_when_titleIsBlank() {
        TaskCreateRequest request = new TaskCreateRequest(
            "  ", null, TaskPriority.LOW, null
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations)
            .extracting(ConstraintViolation::getMessage)
            .noneMatch(message -> message.startsWith("{"));
    }
}
