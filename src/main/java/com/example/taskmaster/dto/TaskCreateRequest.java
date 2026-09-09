package com.example.taskmaster.dto;

import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.validator.PriorityDueDate;
import com.example.taskmaster.validator.UniqueTitle;
import com.example.taskmaster.validator.ValidHighPriorityDueDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// HIGH 優先度なら期限必須、というクロスフィールド検証をクラスレベルで適用する。
@ValidHighPriorityDueDate
public record TaskCreateRequest(
    @UniqueTitle
    @NotBlank(message = "{task.title.required}")
    @Size(max = 100, message = "{task.title.size}")
    String title,

    @Size(max = 500, message = "{task.description.size}")
    String description,

    TaskPriority priority,

    LocalDate dueDate
) implements PriorityDueDate {}
