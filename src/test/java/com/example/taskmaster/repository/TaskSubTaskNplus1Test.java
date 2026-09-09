package com.example.taskmaster.repository;

import com.example.taskmaster.entity.SubTask;
import com.example.taskmaster.entity.Task;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// N+1 問題を Hibernate の Statistics（発行 SQL の本数）で可視化するテスト。
// H2 ベースの @DataJpaTest で十分に再現できるため Docker は不要。
@DataJpaTest
class TaskSubTaskNplus1Test {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Statistics statistics;

    @BeforeEach
    void setUp() {
        // 3 件の Task に、それぞれ 2 件の SubTask をぶら下げる。
        for (int i = 1; i <= 3; i++) {
            Task task = new Task();
            task.setTitle("タスク" + i);
            task.addSubTask(new SubTask("サブ" + i + "-1", task));
            task.addSubTask(new SubTask("サブ" + i + "-2", task));
            entityManager.persist(task);
        }
        entityManager.flush();
        // 永続化コンテキストを空にして、後続の検索が必ず DB へ問い合わせるようにする。
        entityManager.clear();

        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
    }

    @Test
    @DisplayName("findAll後にsubTasksへアクセスすると、1+N回のSELECTが発行される（N+1問題）")
    void should_issueNplus1Queries_when_accessingLazyCollection() {
        statistics.clear();

        // Act: まず Task 一覧を 1 回の SELECT で取得し、その後で各 Task の subTasks にアクセスする
        List<Task> tasks = taskRepository.findAll();
        int subTaskCount = tasks.stream()
            .mapToInt(task -> task.getSubTasks().size())
            .sum();

        // Assert: Task 取得の 1 回 + Task ごとの subTasks 取得 3 回 = 4 回
        assertThat(subTaskCount).isEqualTo(6);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
    }

    @Test
    @DisplayName("findAllWithSubTasks（@EntityGraph）なら、JOIN FETCHで1回のSELECTに集約される")
    void should_issueSingleQuery_when_usingEntityGraph() {
        statistics.clear();

        // Act: @EntityGraph により subTasks を JOIN FETCH で同時取得する
        List<Task> tasks = taskRepository.findAllWithSubTasks();
        int subTaskCount = tasks.stream()
            .mapToInt(task -> task.getSubTasks().size())
            .sum();

        // Assert: subTasks へアクセスしても追加 SELECT は発生しない（合計 1 回）
        assertThat(subTaskCount).isEqualTo(6);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }
}
