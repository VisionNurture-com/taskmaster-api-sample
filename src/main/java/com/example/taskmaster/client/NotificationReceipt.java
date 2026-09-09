package com.example.taskmaster.client;

// 通知 API が返す受領確認。外部 API の応答を読む側の型。
// 相手が壊れた JSON を返す / フィールドを欠く、という異常系をテストで固定するために使う。
public record NotificationReceipt(String receiptId, Boolean accepted) {}
