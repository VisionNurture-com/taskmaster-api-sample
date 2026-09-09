package com.example.taskmaster.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

// status / priority はあえて String で公開する: API のレスポンス契約を enum 実装から切り離し、
// enum 値の改名・追加が JSON 表現を直接壊さないようにするため（API 安定性優先の設計判断）。
// 型安全を重視するなら TaskStatus / TaskPriority enum を直接公開してもよい。
public record TaskResponse(
    Long id,
    String title,
    String description,
    String status,
    String priority,
    LocalDate dueDate,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
