package com.example.taskmaster.service;

import com.example.taskmaster.client.NotificationClient;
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
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

// 外部 API が失敗したとき、その失敗を誰の責務にするか。3 つの型を並べて振る舞いを固定する。
@ExtendWith(MockitoExtension.class)
@DisplayName("通知の失敗を扱う 3 つの型")
class NotificationStrategyTest {

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    @DisplayName("握りつぶす型は、失敗しても呼び出し側へ伝えない")
    void should_swallow_when_strategyIsBestEffort() {
        willThrow(new RuntimeException("connection refused"))
            .given(notificationClient).sendNotification(anyString());

        assertThatCode(() -> notificationService.notifyTaskCreated("会議資料の作成"))
            .doesNotThrowAnyException();

        verify(notificationClient).sendNotification(anyString());
    }

    @Test
    @DisplayName("伝播する型は、失敗をそのまま呼び出し側へ渡す")
    void should_propagate_when_strategyIsFailFast() {
        willThrow(new RuntimeException("connection refused"))
            .given(notificationClient).sendNotification(anyString());

        assertThatThrownBy(() -> notificationService.notifyTaskCreatedOrFail("会議資料の作成"))
            .isInstanceOf(RuntimeException.class)
            .hasMessage("connection refused");
    }

    @Test
    @DisplayName("再試行する型は、決めた回数まで試して諦める")
    void should_retryUpToLimit_when_strategyIsRetry() {
        willThrow(new RuntimeException("connection refused"))
            .given(notificationClient).sendNotification(anyString());

        int attempt = notificationService.notifyTaskCreatedWithRetry("会議資料の作成", 3);

        assertThat(attempt).isEqualTo(-1);
        verify(notificationClient, times(3)).sendNotification(anyString());
    }

    @Test
    @DisplayName("再試行する型は、成功した回で止まる")
    void should_stopAtFirstSuccess_when_strategyIsRetry() {
        int attempt = notificationService.notifyTaskCreatedWithRetry("会議資料の作成", 3);

        assertThat(attempt).isEqualTo(1);
        verify(notificationClient, times(1)).sendNotification(anyString());
    }
}
