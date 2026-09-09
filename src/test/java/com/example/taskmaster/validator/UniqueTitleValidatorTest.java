package com.example.taskmaster.validator;

import com.example.taskmaster.controller.TaskController;
import com.example.taskmaster.dto.TaskCreateRequest;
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
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@WebMvcTest(TaskController.class)   // DB を起動せず、Spring の Validator だけを使う
class UniqueTitleValidatorTest {

    @Autowired
    private Validator validator;   // Spring が組み立てた Validator

    @MockitoBean
    private TaskRepository taskRepository;

    @MockitoBean
    private TaskService taskService;   // @WebMvcTest(TaskController.class) の依存

    @Test
    @DisplayName("注入したリポジトリが呼ばれ、重複タイトルが違反になる")
    void should_callRepository_when_titleDuplicated() {
        given(taskRepository.existsByTitle("設計レビュー")).willReturn(true);

        TaskCreateRequest request = new TaskCreateRequest(
            "設計レビュー", null, TaskPriority.LOW, null
        );

        Set<ConstraintViolation<TaskCreateRequest>> violations =
            validator.validate(request);

        assertThat(violations).hasSize(1);
        then(taskRepository).should().existsByTitle("設計レビュー");
    }
}
