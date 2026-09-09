package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
// Spring Boot 4 の新パッケージ
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

// Testcontainers の実 PostgreSQL に対するリポジトリテスト。
// @ActiveProfiles("test") を付けないと application-test.yml が効かず、スキーマが作られない。
@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TaskRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:17");

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TaskRepository taskRepository;

    @Test
    @DisplayName("タスクを保存すると、IDが自動採番される")
    void should_assignId_when_taskIsSaved() {
        // Arrange
        Task task = new Task();
        task.setTitle("テストタスク");
        task.setDescription("テストの説明");

        // Act
        Task saved = taskRepository.save(task);

        // Assert
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getTitle()).isEqualTo("テストタスク");
        assertThat(saved.getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(saved.getPriority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("IDでタスクを検索すると、該当するタスクが返される")
    void should_findTask_when_searchedById() {
        // Arrange
        Task task = new Task();
        task.setTitle("検索テスト");
        task.setDescription("検索の説明");
        Task persisted = entityManager.persistAndFlush(task);

        // Act
        Optional<Task> found = taskRepository.findById(persisted.getId());

        // Assert
        assertThat(found).isPresent();
        assertThat(found.get().getTitle()).isEqualTo("検索テスト");
    }

    @Test
    @DisplayName("タスクを削除すると、検索結果が空になる")
    void should_returnEmpty_when_taskIsDeleted() {
        // Arrange
        Task task = new Task();
        task.setTitle("削除テスト");
        Task persisted = entityManager.persistAndFlush(task);
        Long id = persisted.getId();

        // Act
        taskRepository.deleteById(id);
        entityManager.flush();

        // Assert
        Optional<Task> found = taskRepository.findById(id);
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("ステータスでタスクを検索すると、該当するタスクのみ返される")
    void should_returnFilteredTasks_when_searchedByStatus() {
        // Arrange
        Task todo = new Task();
        todo.setTitle("TODOタスク");
        todo.setStatus(TaskStatus.TODO);
        entityManager.persistAndFlush(todo);

        Task done = new Task();
        done.setTitle("完了タスク");
        done.setStatus(TaskStatus.DONE);
        entityManager.persistAndFlush(done);

        // Act
        var todoTasks = taskRepository.findByStatus(TaskStatus.TODO);

        // Assert
        assertThat(todoTasks).hasSize(1);
        assertThat(todoTasks.get(0).getTitle()).isEqualTo("TODOタスク");
    }

    @Test
    @DisplayName("期限前のタスクを検索すると、該当するタスクが返される")
    void should_returnTasks_when_dueDateIsBefore() {
        // Arrange
        Task urgent = new Task();
        urgent.setTitle("期限間近");
        urgent.setDueDate(LocalDate.of(2026, 4, 10));
        entityManager.persistAndFlush(urgent);

        Task future = new Task();
        future.setTitle("余裕あり");
        future.setDueDate(LocalDate.of(2026, 12, 31));
        entityManager.persistAndFlush(future);

        // Act
        var urgentTasks = taskRepository.findByDueDateBefore(
            LocalDate.of(2026, 5, 1));

        // Assert
        assertThat(urgentTasks).hasSize(1);
        assertThat(urgentTasks.get(0).getTitle()).isEqualTo("期限間近");
    }
}
