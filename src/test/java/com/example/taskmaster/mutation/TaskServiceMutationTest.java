// ミューテーションテストで生き残ったミュータント（Survivor）を倒すための補強テスト。
// TaskService の実際の API の挙動に合わせて書いている（戻り値・条件分岐・void 呼び出しを検証）。
package com.example.taskmaster.mutation;

import com.example.taskmaster.dto.TaskCreateRequest;
import com.example.taskmaster.dto.TaskResponse;
import com.example.taskmaster.dto.TaskUpdateRequest;
import com.example.taskmaster.entity.Task;
import com.example.taskmaster.entity.TaskPriority;
import com.example.taskmaster.entity.TaskStatus;
import com.example.taskmaster.exception.TaskNotFoundException;
import com.example.taskmaster.repository.TaskRepository;
import com.example.taskmaster.service.NotificationService;
import com.example.taskmaster.service.TaskService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
@DisplayName("TaskService ミューテーションテスト補強（実 API 整合版）")
class TaskServiceMutationTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private TaskService taskService;

    // save がモックでも「渡された Task をそのまま返す」ことで、戻り値マッピングを検証できるようにする。
    private void givenSaveReturnsArgument() {
        given(taskRepository.save(any(Task.class))).willAnswer(inv -> inv.getArgument(0));
    }

    // === getAllTasks 戻り値検証（戻り値変更・空オブジェクト返却ミュータントを Kill）===

    @Nested
    @DisplayName("getAllTasks 戻り値検証")
    class GetAllTasksReturnValue {

        @Test
        @DisplayName("タスクが存在する場合、件数と内容を保ったリストが返される")
        void should_return_correct_list_when_tasks_exist() {
            Task task1 = new Task();
            task1.setTitle("タスク1");
            Task task2 = new Task();
            task2.setTitle("タスク2");
            given(taskRepository.findAll()).willReturn(List.of(task1, task2));

            List<TaskResponse> result = taskService.getAllTasks();

            assertThat(result)
                .hasSize(2)
                .extracting(TaskResponse::title)
                .containsExactly("タスク1", "タスク2");
        }

        @Test
        @DisplayName("タスクが存在しない場合、空リストが返される")
        void should_return_empty_list_when_no_tasks() {
            given(taskRepository.findAll()).willReturn(List.of());

            assertThat(taskService.getAllTasks()).isEmpty();
        }
    }

    // === getTask 戻り値・例外検証（戻り値 null 化・orElseThrow ラムダの No Coverage を解消）===

    @Nested
    @DisplayName("getTask 戻り値検証")
    class GetTaskReturnValue {

        @Test
        @DisplayName("存在するIDでは、対象タスクの内容がレスポンスに反映される")
        void should_return_mapped_response_when_task_exists() {
            Task task = new Task();
            task.setTitle("検索対象");
            task.setDescription("説明文");
            given(taskRepository.findById(1L)).willReturn(Optional.of(task));

            TaskResponse result = taskService.getTask(1L);

            assertThat(result).isNotNull();
            assertThat(result.title()).isEqualTo("検索対象");
            assertThat(result.description()).isEqualTo("説明文");
        }

        @Test
        @DisplayName("存在しないIDでは、TaskNotFoundExceptionが投げられる")
        void should_throw_when_task_not_found() {
            given(taskRepository.findById(99L)).willReturn(Optional.empty());

            assertThatThrownBy(() -> taskService.getTask(99L))
                .isInstanceOf(TaskNotFoundException.class);
        }
    }

    // === createTask 実挙動（各フィールド設定の void 呼び出し・priority 既定値の条件分岐・戻り値を Kill）===

    @Nested
    @DisplayName("createTask 実挙動")
    class CreateTaskBehavior {

        @Test
        @DisplayName("作成時、title/description/dueDate がレスポンスに正しく反映される")
        void should_map_all_fields_to_response() {
            LocalDate due = LocalDate.of(2099, 12, 31);
            TaskCreateRequest request =
                new TaskCreateRequest("新規タスク", "説明文", TaskPriority.HIGH, due);
            givenSaveReturnsArgument();

            TaskResponse result = taskService.createTask(request);

            assertThat(result).isNotNull();
            assertThat(result.title()).isEqualTo("新規タスク");
            assertThat(result.description()).isEqualTo("説明文");
            assertThat(result.dueDate()).isEqualTo(due);
        }

        @Test
        @DisplayName("priority を指定した場合、その値がそのまま使われる")
        void should_use_given_priority_when_present() {
            TaskCreateRequest request =
                new TaskCreateRequest("タスク", "説明", TaskPriority.HIGH, LocalDate.of(2099, 1, 1));
            givenSaveReturnsArgument();

            TaskResponse result = taskService.createTask(request);

            assertThat(result.priority()).isEqualTo("HIGH");
        }

        @Test
        @DisplayName("priority が null の場合、既定値 MEDIUM が補われる")
        void should_default_priority_to_medium_when_null() {
            TaskCreateRequest request =
                new TaskCreateRequest("タスク", "説明", null, null);
            givenSaveReturnsArgument();

            TaskResponse result = taskService.createTask(request);

            assertThat(result.priority()).isEqualTo("MEDIUM");
        }

        @Test
        @DisplayName("作成時、タイトルを引数に通知サービスが呼ばれる")
        void should_notify_with_title_on_create() {
            TaskCreateRequest request =
                new TaskCreateRequest("通知タスク", "説明", TaskPriority.MEDIUM, null);
            givenSaveReturnsArgument();

            taskService.createTask(request);

            verify(notificationService).notifyTaskCreated(anyString());
        }
    }

    // === updateTask 実挙動（フィールド設定の void 呼び出し・status/priority の null ガード条件分岐を Kill）===

    @Nested
    @DisplayName("updateTask 実挙動")
    class UpdateTaskBehavior {

        @Test
        @DisplayName("title/description/dueDate が指定値でレスポンスに反映される")
        void should_map_fields_to_response() {
            Task existing = new Task();
            existing.setTitle("旧タイトル");
            given(taskRepository.findById(1L)).willReturn(Optional.of(existing));
            givenSaveReturnsArgument();

            LocalDate due = LocalDate.of(2099, 6, 30);
            TaskUpdateRequest request =
                new TaskUpdateRequest("新タイトル", "新説明", TaskStatus.TODO, TaskPriority.MEDIUM, due);
            TaskResponse result = taskService.updateTask(1L, request);

            assertThat(result.title()).isEqualTo("新タイトル");
            assertThat(result.description()).isEqualTo("新説明");
            assertThat(result.dueDate()).isEqualTo(due);
        }

        @Test
        @DisplayName("status を指定した場合、その値で更新される")
        void should_update_status_when_present() {
            Task existing = new Task(); // 既定 status = TODO
            given(taskRepository.findById(1L)).willReturn(Optional.of(existing));
            givenSaveReturnsArgument();

            TaskUpdateRequest request =
                new TaskUpdateRequest("t", null, TaskStatus.DONE, TaskPriority.MEDIUM, null);
            TaskResponse result = taskService.updateTask(1L, request);

            assertThat(result.status()).isEqualTo("DONE");
        }

        @Test
        @DisplayName("status が null の場合、既存の status が維持される")
        void should_keep_existing_status_when_null() {
            Task existing = new Task();
            existing.setStatus(TaskStatus.IN_PROGRESS);
            given(taskRepository.findById(1L)).willReturn(Optional.of(existing));
            givenSaveReturnsArgument();

            TaskUpdateRequest request =
                new TaskUpdateRequest("t", null, null, TaskPriority.MEDIUM, null);
            TaskResponse result = taskService.updateTask(1L, request);

            assertThat(result.status()).isEqualTo("IN_PROGRESS");
        }

        @Test
        @DisplayName("priority を指定した場合、その値で更新される")
        void should_update_priority_when_present() {
            Task existing = new Task(); // 既定 priority = MEDIUM
            given(taskRepository.findById(1L)).willReturn(Optional.of(existing));
            givenSaveReturnsArgument();

            TaskUpdateRequest request =
                new TaskUpdateRequest("t", null, TaskStatus.TODO, TaskPriority.LOW, null);
            TaskResponse result = taskService.updateTask(1L, request);

            assertThat(result.priority()).isEqualTo("LOW");
        }

        @Test
        @DisplayName("priority が null の場合、既存の priority が維持される")
        void should_keep_existing_priority_when_null() {
            Task existing = new Task();
            existing.setPriority(TaskPriority.HIGH);
            given(taskRepository.findById(1L)).willReturn(Optional.of(existing));
            givenSaveReturnsArgument();

            TaskUpdateRequest request =
                new TaskUpdateRequest("t", null, TaskStatus.TODO, null, LocalDate.of(2099, 1, 1));
            TaskResponse result = taskService.updateTask(1L, request);

            assertThat(result.priority()).isEqualTo("HIGH");
        }

        @Test
        @DisplayName("updateTask は無条件に setTitle するため、title=null は旧値を維持せず null で上書きする")
        void real_updateTask_overwrites_title_even_when_null() {
            Task existing = new Task();
            existing.setTitle("元のタイトル");
            given(taskRepository.findById(1L)).willReturn(Optional.of(existing));
            givenSaveReturnsArgument();

            TaskUpdateRequest request =
                new TaskUpdateRequest(null, "新しい説明", TaskStatus.TODO, TaskPriority.MEDIUM, null);
            TaskResponse result = taskService.updateTask(1L, request);

            // この設計では null ガードしないため、title=null はそのまま null で上書きされる
            assertThat(result.title()).isNull();
        }

        @Test
        @DisplayName("存在しないIDの更新では、TaskNotFoundExceptionが投げられる")
        void should_throw_when_target_not_found() {
            given(taskRepository.findById(99L)).willReturn(Optional.empty());

            TaskUpdateRequest request =
                new TaskUpdateRequest("t", null, TaskStatus.TODO, TaskPriority.MEDIUM, null);
            assertThatThrownBy(() -> taskService.updateTask(99L, request))
                .isInstanceOf(TaskNotFoundException.class);
        }
    }

    // === deleteTask 呼び出し検証（存在チェックの条件分岐・deleteById の void 呼び出しを Kill）===

    @Nested
    @DisplayName("deleteTask 呼び出し検証")
    class DeleteVerification {

        @Test
        @DisplayName("存在するタスクの削除でrepository.deleteByIdが呼ばれる")
        void should_call_repository_delete_when_task_exists() {
            given(taskRepository.existsById(1L)).willReturn(true);

            taskService.deleteTask(1L);

            verify(taskRepository).deleteById(1L);
        }

        @Test
        @DisplayName("存在しないタスクの削除で例外が発生し、deleteByIdは呼ばれない")
        void should_throw_when_task_not_found() {
            given(taskRepository.existsById(99L)).willReturn(false);

            assertThatThrownBy(() -> taskService.deleteTask(99L))
                .isInstanceOf(TaskNotFoundException.class); // RuntimeException のサブクラス
            verify(taskRepository, never()).deleteById(99L);
        }
    }
}
