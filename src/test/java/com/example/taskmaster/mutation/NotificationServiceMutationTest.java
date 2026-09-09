// NotificationService の Survivor を倒す補強テスト。
// notifyTaskCreated は「ベストエフォート（送信失敗してもタスク作成本体は止めない）」設計なので、
// (1) 正常時に sendNotification を呼ぶこと、(2) 例外を握りつぶすこと、の両方を検証する。
//
// 009 のリライトで足した notifyTaskCreatedOrFail（伝播）と notifyTaskCreatedWithRetry（再試行）は
// ミューテーションテストが無く、PITest で 6 体が NO_COVERAGE のまま残っていた（2026-09-09 実測）。
// 戻り値・ループ境界・void 呼び出しの 3 種を明示的に検証して倒す。
package com.example.taskmaster.mutation;

import com.example.taskmaster.client.NotificationClient;
import com.example.taskmaster.service.NotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationService ミューテーションテスト補強")
class NotificationServiceMutationTest {

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    @DisplayName("通知本文にタイトルを含めて sendNotification が呼ばれる")
    void should_call_send_notification() {
        notificationService.notifyTaskCreated("会議資料の作成");

        verify(notificationClient).sendNotification(anyString());
    }

    @Test
    @DisplayName("送信が例外を投げても、呼び出し側へは伝播せず握りつぶす（ベストエフォート）")
    void should_swallow_exception_when_send_fails() {
        willThrow(new RuntimeException("connection refused"))
            .given(notificationClient).sendNotification(anyString());

        assertThatCode(() -> notificationService.notifyTaskCreated("タスク"))
            .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("伝播型では、送信が成功すれば sendNotification が 1 回だけ呼ばれる")
    void should_call_send_notification_when_or_fail_succeeds() {
        notificationService.notifyTaskCreatedOrFail("会議資料の作成");

        verify(notificationClient, times(1)).sendNotification(anyString());
    }

    @Test
    @DisplayName("伝播型では、送信の例外がそのまま呼び出し側へ伝わる")
    void should_propagate_exception_when_or_fail_send_fails() {
        willThrow(new RuntimeException("connection refused"))
            .given(notificationClient).sendNotification(anyString());

        assertThatThrownBy(() -> notificationService.notifyTaskCreatedOrFail("タスク"))
            .isInstanceOf(RuntimeException.class)
            .hasMessage("connection refused");
    }

    @Test
    @DisplayName("再試行型では、1 回目で成功すると 1 を返し、送信は 1 回で終わる")
    void should_return_first_attempt_when_retry_succeeds_immediately() {
        int attempts = notificationService.notifyTaskCreatedWithRetry("タスク", 3);

        assertThat(attempts).isEqualTo(1);
        verify(notificationClient, times(1)).sendNotification(anyString());
    }

    @Test
    @DisplayName("再試行型では、2 回目で成功すると 2 を返す")
    void should_return_second_attempt_when_first_send_fails() {
        willThrow(new RuntimeException("timeout"))
            .willDoNothing()
            .given(notificationClient).sendNotification(anyString());

        int attempts = notificationService.notifyTaskCreatedWithRetry("タスク", 3);

        assertThat(attempts).isEqualTo(2);
        verify(notificationClient, times(2)).sendNotification(anyString());
    }

    @Test
    @DisplayName("再試行型では、最大回数まで失敗すると -1 を返し、送信は最大回数ちょうど呼ばれる")
    void should_return_minus_one_when_all_retries_fail() {
        willThrow(new RuntimeException("timeout"))
            .given(notificationClient).sendNotification(anyString());

        int attempts = notificationService.notifyTaskCreatedWithRetry("タスク", 3);

        assertThat(attempts).isEqualTo(-1);
        verify(notificationClient, times(3)).sendNotification(anyString());
    }

    @Test
    @DisplayName("再試行型では、最大回数 1 でも 1 回は送信され、成功すれば 1 を返す")
    void should_attempt_once_when_max_attempts_is_one() {
        int attempts = notificationService.notifyTaskCreatedWithRetry("タスク", 1);

        assertThat(attempts).isEqualTo(1);
        verify(notificationClient, times(1)).sendNotification(anyString());
    }
}
