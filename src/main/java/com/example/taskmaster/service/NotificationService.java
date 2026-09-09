package com.example.taskmaster.service;

import com.example.taskmaster.client.NotificationClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// 通知はベストエフォート。送信に失敗してもタスク作成本体は止めない（try-catch で握る）。
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationClient notificationClient;

    public NotificationService(NotificationClient notificationClient) {
        this.notificationClient = notificationClient;
    }

    // 型 1: 握りつぶす（ベストエフォート）。TaskService が使う既定の設計。
    public void notifyTaskCreated(String taskTitle) {
        try {
            notificationClient.sendNotification("タスク作成: " + taskTitle);
        } catch (Exception e) {
            log.warn("通知の送信に失敗しました: {}", e.getMessage());
        }
    }

    // 型 2: 呼び出し側へ伝播する。通知が届かないことを業務上の失敗として扱う場合。
    public void notifyTaskCreatedOrFail(String taskTitle) {
        notificationClient.sendNotification("タスク作成: " + taskTitle);
    }

    // 型 3: 決めた回数だけ試してから諦める。最後まで失敗したら握りつぶす。
    // 🔴 connect と read のタイムアウトは例外の型で区別できない（cause はどちらも
    //    SocketTimeoutException で、違いはメッセージだけ）。そのため「接続だけ再試行する」
    //    という分岐は書けず、時間切れは一様に扱う。
    public int notifyTaskCreatedWithRetry(String taskTitle, int maxAttempts) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                notificationClient.sendNotification("タスク作成: " + taskTitle);
                return attempt;
            } catch (Exception e) {
                log.warn("通知の送信に失敗しました（{} 回目 / 最大 {} 回）: {}",
                    attempt, maxAttempts, e.getMessage());
            }
        }
        return -1;
    }
}
