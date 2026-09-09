package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    // 004: @UniqueTitle が重複判定に使う派生クエリ。
    boolean existsByTitle(String title);

    List<Task> findByStatus(TaskStatus status);
    List<Task> findByPriority(TaskPriority priority);
    List<Task> findByDueDateBefore(LocalDate date);

    // subTasks を JOIN FETCH で一括取得し、N+1 を解消する版。
    // @EntityGraph で取得対象の関連を指定すると、Spring Data JPA が LEFT JOIN FETCH を組み立てる。
    @EntityGraph(attributePaths = "subTasks")
    @Query("select t from Task t")
    List<Task> findAllWithSubTasks();
}
