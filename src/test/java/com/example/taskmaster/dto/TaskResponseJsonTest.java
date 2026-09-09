package com.example.taskmaster.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class TaskResponseJsonTest {

    @Autowired
    private JacksonTester<TaskResponse> json;

    @Test
    @DisplayName("TaskResponseがJSONに正しくシリアライズされる")
    void should_serializeToJson() throws Exception {
        // Arrange
        LocalDateTime now = LocalDateTime.of(2026, 4, 1, 10, 0, 0);
        TaskResponse task = new TaskResponse(
            1L, "タスク1", "説明1", "TODO", "MEDIUM",
            LocalDate.of(2026, 4, 30), now, now
        );

        // Act & Assert
        assertThat(json.write(task))
            .hasJsonPathNumberValue("$.id")
            .extractingJsonPathNumberValue("$.id").isEqualTo(1);

        assertThat(json.write(task))
            .hasJsonPathStringValue("$.title")
            .extractingJsonPathStringValue("$.title").isEqualTo("タスク1");

        assertThat(json.write(task))
            .hasJsonPathStringValue("$.status")
            .extractingJsonPathStringValue("$.status").isEqualTo("TODO");
    }

    @Test
    @DisplayName("JSONからTaskResponseに正しくデシリアライズされる")
    void should_deserializeFromJson() throws Exception {
        // Arrange
        String content = """
            {
                "id": 1,
                "title": "タスク1",
                "description": "説明1",
                "status": "TODO",
                "priority": "MEDIUM",
                "dueDate": "2026-04-30",
                "createdAt": "2026-04-01T10:00:00",
                "updatedAt": "2026-04-01T10:00:00"
            }
            """;

        // Act & Assert
        assertThat(json.parse(content))
            .usingRecursiveComparison()
            .isEqualTo(new TaskResponse(
                1L, "タスク1", "説明1", "TODO", "MEDIUM",
                LocalDate.of(2026, 4, 30),
                LocalDateTime.of(2026, 4, 1, 10, 0, 0),
                LocalDateTime.of(2026, 4, 1, 10, 0, 0)
            ));
    }
}
