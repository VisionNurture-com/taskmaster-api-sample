package com.example.taskmaster.validator;

import com.example.taskmaster.repository.TaskRepository;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// タイトルの重複を判定するため、コンストラクタで TaskRepository を受け取る。
public class UniqueTitleValidator
        implements ConstraintValidator<UniqueTitle, String> {

    private final TaskRepository taskRepository;

    public UniqueTitleValidator(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Override
    public boolean isValid(String title, ConstraintValidatorContext context) {
        if (title == null || title.isBlank()) {
            return true;  // 未入力の判定は @NotBlank の責務
        }
        return !taskRepository.existsByTitle(title);
    }
}
