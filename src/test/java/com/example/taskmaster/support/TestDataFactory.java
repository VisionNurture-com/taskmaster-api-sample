package com.example.taskmaster.support;

import com.example.taskmaster.dto.TaskCreateRequest;
import com.example.taskmaster.dto.TaskUpdateRequest;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;

/**
 * テストデータ生成ユーティリティ。
 * 全テストクラスで共通のテストデータを作成する。
 */
public final class TestDataFactory {

    private TestDataFactory() {
        // インスタンス化防止
    }

    /**
     * Taskエンティティを作成する（status は new Task() の既定 TODO）。
     */
    public static Task createTask(String title) {
        Task task = new Task();
        task.setTitle(title);
        task.setDescription("テスト用の説明: " + title);
        task.setStatus(TaskStatus.TODO);
        return task;
    }

    /**
     * 完了済みTaskエンティティを作成する。
     */
    public static Task createCompletedTask(String title) {
        Task task = createTask(title);
        task.setStatus(TaskStatus.DONE);
        return task;
    }

    /**
     * タスク作成リクエストを作成する。
     */
    public static TaskCreateRequest createTaskRequest(String title) {
        return new TaskCreateRequest(title, "テスト用の説明: " + title, TaskPriority.MEDIUM, null);
    }

    /**
     * タスク更新リクエストを作成する。
     */
    public static TaskUpdateRequest createUpdateRequest(String title) {
        return new TaskUpdateRequest(title, "更新後の説明: " + title, TaskStatus.TODO, TaskPriority.MEDIUM, null);
    }
}
