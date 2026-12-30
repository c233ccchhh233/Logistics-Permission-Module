package com.example.logistics.service.impl;

import com.example.logistics.domain.entity.OperationLog;
import com.example.logistics.domain.entity.OperationLogBackup;
import com.example.logistics.domain.entity.SystemSetting;
import com.example.logistics.service.LogBackupService;
import com.example.logistics.service.OperationLogBackupService;
import com.example.logistics.service.OperationLogService;
import com.example.logistics.service.SystemSettingService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LogBackupServiceImpl implements LogBackupService {
    private static final String KEY_AUTO_BACKUP_ENABLED = "log_auto_backup_enabled";
    private static final String KEY_OPERATION_BACKUP_LAST_ID = "operation_log_backup_last_id";

    private final OperationLogService operationLogService;
    private final OperationLogBackupService operationLogBackupService;
    private final SystemSettingService systemSettingService;

    public LogBackupServiceImpl(OperationLogService operationLogService, OperationLogBackupService operationLogBackupService, SystemSettingService systemSettingService) {
        this.operationLogService = operationLogService;
        this.operationLogBackupService = operationLogBackupService;
        this.systemSettingService = systemSettingService;
    }

    private SystemSetting getOrCreate(String key, String defaultValue) {
        SystemSetting setting = systemSettingService.lambdaQuery().eq(SystemSetting::getSettingKey, key).one();
        if (setting != null) {
            return setting;
        }
        setting = new SystemSetting();
        setting.setSettingKey(key);
        setting.setSettingValue(defaultValue);
        systemSettingService.save(setting);
        return setting;
    }

    @Override
    public boolean isAutoBackupEnabled() {
        SystemSetting setting = getOrCreate(KEY_AUTO_BACKUP_ENABLED, "false");
        return "true".equalsIgnoreCase(setting.getSettingValue());
    }

    @Override
    public void setAutoBackupEnabled(boolean enabled) {
        SystemSetting setting = getOrCreate(KEY_AUTO_BACKUP_ENABLED, "false");
        setting.setSettingValue(enabled ? "true" : "false");
        systemSettingService.updateById(setting);
    }

    private long getLastBackupId() {
        SystemSetting setting = getOrCreate(KEY_OPERATION_BACKUP_LAST_ID, "0");
        try {
            return Long.parseLong(setting.getSettingValue());
        } catch (Exception e) {
            return 0L;
        }
    }

    private void setLastBackupId(long lastId) {
        SystemSetting setting = getOrCreate(KEY_OPERATION_BACKUP_LAST_ID, "0");
        setting.setSettingValue(String.valueOf(lastId));
        systemSettingService.updateById(setting);
    }

    @Override
    public int backupOperationLogs() {
        long lastId = getLastBackupId();
        List<OperationLog> logs = operationLogService.lambdaQuery()
                .gt(OperationLog::getId, lastId)
                .orderByAsc(OperationLog::getId)
                .last("limit 5000")
                .list();
        if (logs.isEmpty()) {
            return 0;
        }
        String now = LocalDateTime.now().toString();
        List<OperationLogBackup> backups = logs.stream().map(l -> {
            OperationLogBackup b = new OperationLogBackup();
            b.setSourceId(l.getId());
            b.setUserId(l.getUserId());
            b.setUsername(l.getUsername());
            b.setAction(l.getAction());
            b.setDetail(l.getDetail());
            b.setNote(l.getNote());
            b.setOperationTime(l.getOperationTime());
            b.setBackupTime(now);
            return b;
        }).toList();
        operationLogBackupService.saveBatch(backups);
        long maxId = logs.get(logs.size() - 1).getId() == null ? lastId : logs.get(logs.size() - 1).getId();
        if (maxId > lastId) {
            setLastBackupId(maxId);
        }
        return backups.size();
    }
}
