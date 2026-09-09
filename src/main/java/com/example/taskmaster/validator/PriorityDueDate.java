package com.example.taskmaster.validator;

import com.example.taskmaster.entity.TaskPriority;

import java.time.LocalDate;

/**
 * 優先度と期限を持つリクエストの共通契約。
 * これを実装することで、作成・更新の両リクエストに同一の
 * クロスフィールド検証（{@link ValidHighPriorityDueDate}）を適用できる。
 */
public interface PriorityDueDate {
    TaskPriority priority();
    LocalDate dueDate();
}
