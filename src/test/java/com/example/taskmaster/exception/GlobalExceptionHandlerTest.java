package com.example.taskmaster.exception;

import com.example.taskmaster.controller.TaskController;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // Spring Boot 4 の新パッケージ
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    // 004: TaskCreateRequest の @UniqueTitle が UniqueTitleValidator を組み立てるため、
    // その依存を @WebMvcTest のコンテキストへ用意する（既定の false = 重複なし）。
    @MockitoBean
    private TaskRepository taskRepository;

    @Test
    @DisplayName("TaskNotFoundExceptionがRFC 9457形式で返される")
    void should_returnProblemDetail_when_taskNotFound() throws Exception {
        given(taskService.getTask(999L))
            .willThrow(new TaskNotFoundException(999L));

        mockMvc.perform(get("/api/tasks/999")
                .header(GlobalExceptionHandler.TRACE_HEADER, "trace-0001"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.type").value(
                "https://example.com/problems/task-not-found"))
            .andExpect(jsonPath("$.title").value("タスクが見つかりません"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.detail").value(
                "タスクが見つかりません: ID=999"))
            .andExpect(jsonPath("$.errorCode").value("TASK_NOT_FOUND"))
            .andExpect(jsonPath("$.traceId").value("trace-0001"));
    }

    @Test
    @DisplayName("バリデーションエラーがRFC 9457形式で返される")
    void should_returnProblemDetailWithErrors_when_validationFails()
            throws Exception {
        mockMvc.perform(post("/api/tasks")
                .contentType("application/json")
                .content("{\"title\": \"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.type").value(
                "https://example.com/problems/validation-error"))
            .andExpect(jsonPath("$.title").value("入力値が不正です"))
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.errors[0].pointer").value("#/title"));
    }

    @Test
    @DisplayName("同じフィールドに2件の違反があっても、応答に2件とも残る")
    void should_keepBothViolations_when_sameFieldHasTwoErrors()
            throws Exception {
        mockMvc.perform(post("/api/tasks")
                .contentType("application/json")
                .content("{\"title\":\"検証用タスク\",\"priority\":\"HIGH\",\"dueDate\":null}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors", hasSize(2)))
            .andExpect(jsonPath("$.errors[0].pointer").value("#/dueDate"))
            .andExpect(jsonPath("$.errors[1].pointer").value("#/dueDate"));
    }

    @Test
    @DisplayName("ErrorResponseExceptionを継承した例外は、ハンドラなしでRFC 9457形式を返す")
    void should_returnProblemDetail_when_errorResponseExceptionThrown()
            throws Exception {
        given(taskService.getTask(1L))
            .willThrow(new TaskConflictException("設計レビュー"));

        mockMvc.perform(get("/api/tasks/1"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.type").value(
                "https://example.com/problems/task-conflict"))
            .andExpect(jsonPath("$.title").value("タスクが重複しています"))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.errorCode").value("TASK_CONFLICT"));
    }

    // ResponseEntityExceptionHandler の継承がもたらす差分を固定する 2 本。
    // 継承を外すと、いずれもステータスだけが返り Content-Type と本文が空になる。
    @Test
    @DisplayName("マッピングのないメソッドで呼ぶと、405の応答にもRFC 9457形式の本文が付く")
    void should_returnProblemDetailBody_when_methodNotSupported() throws Exception {
        mockMvc.perform(patch("/api/tasks/1"))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(content().contentTypeCompatibleWith(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(405))
            .andExpect(jsonPath("$.instance").value("/api/tasks/1"));
    }

    @Test
    @DisplayName("対応していないContent-Typeで呼ぶと、415の応答にもRFC 9457形式の本文が付く")
    void should_returnProblemDetailBody_when_mediaTypeNotSupported() throws Exception {
        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.TEXT_PLAIN)
                .content("plain text"))
            .andExpect(status().isUnsupportedMediaType())
            .andExpect(content().contentTypeCompatibleWith(
                MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.status").value(415))
            .andExpect(jsonPath("$.instance").value("/api/tasks"));
    }
}
