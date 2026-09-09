package com.example.taskmaster.repository;

import com.example.taskmaster.entity.Task;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 【学習ポイント: IDENTITY と明示 id の落とし穴】
// テストデータ(@Sql)で id を明示 INSERT しても、PostgreSQL の IDENTITY シーケンスは進まない。
// その後 @GeneratedValue(IDENTITY) で自動採番 save すると、シーケンスが返す id が
// 既存の明示 id と衝突して一意制約違反になる。
// → 教訓: テストデータでは id を明示せず採番に任せる / または投入後にシーケンスを setval で同期する。
// 本テストはこの落とし穴を「再現して示す」もの。
@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TaskIdentityCollisionTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>("postgres:17");

    @Autowired
    private TaskRepository taskRepository;

    @Test
    @Sql("/test-data/tasks.sql") // 明示 id 1,2,3 を INSERT（IDENTITY シーケンスは未更新のまま）
    @DisplayName("明示 id 投入後に自動採番 save すると id が衝突して一意制約違反になる（落とし穴の実演）")
    void identity_sequence_collides_with_explicitly_inserted_ids() {
        Task task = new Task();
        task.setTitle("自動採番タスク");

        // シーケンスは 1 のままなので id=1 を生成 → 既存の明示 id=1 と衝突する
        assertThatThrownBy(() -> taskRepository.saveAndFlush(task))
            .isInstanceOf(DataIntegrityViolationException.class);
    }
}
