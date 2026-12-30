package com.example.logistics.service;

public interface LogBackupService {
    int backupOperationLogs();

    boolean isAutoBackupEnabled();

    void setAutoBackupEnabled(boolean enabled);
}

