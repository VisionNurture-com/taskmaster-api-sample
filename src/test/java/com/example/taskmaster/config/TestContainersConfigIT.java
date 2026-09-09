package com.example.taskmaster.config;

import com.example.taskmaster.repository.TaskRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

// @ActiveProfiles("test") を付けないと application-test.yml の ddl-auto: create-drop が効かず、
// 実 PostgreSQL にスキーマが作られない。
@SpringBootTest
@Import(TestContainersConfig.class)
@ActiveProfiles("test")
class TestContainersConfigIT {

    @Autowired
    private TaskRepository taskRepository;

    @Test
    @DisplayName("TestContainersConfigでPostgreSQLに接続できること")
    void should_connect_to_postgres_when_using_test_config() {
        // Given & When
        long count = taskRepository.count();

        // Then
        assertThat(count).isGreaterThanOrEqualTo(0);
    }
}
