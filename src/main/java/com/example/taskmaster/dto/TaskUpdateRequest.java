package com.example.taskmaster.dto;

import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.example.taskmaster.validator.PriorityDueDate;
import com.example.taskmaster.validator.ValidHighPriorityDueDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// 作成と同じく「HIGH 優先度は期限必須」を更新にも一貫適用する（create だけ検証する不整合を解消）。
@ValidHighPriorityDueDate
public record TaskUpdateRequest(
    @NotBlank(message = "タイトルは必須です")
    @Size(max = 100, message = "タイトルは100文字以内で入力してください")
    String title,

    @Size(max = 500, message = "説明は500文字以内で入力してください")
    String description,

    TaskStatus status,

    TaskPriority priority,

    LocalDate dueDate
) implements PriorityDueDate {}
