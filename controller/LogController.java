package com.example.logistics.controller.log;

import com.example.logistics.common.ApiResponse;
import com.example.logistics.common.ErrorCode;
import com.example.logistics.domain.entity.LoginLog;
import com.example.logistics.domain.entity.OperationLog;
import com.example.logistics.domain.entity.OperationLogBackup;
import com.example.logistics.dto.log.AutoBackupSettingRequest;
import com.example.logistics.dto.log.LogLevelRequest;
import com.example.logistics.dto.log.LogNoteRequest;
import com.example.logistics.exception.BusinessException;
import com.example.logistics.service.LogBackupService;
import com.example.logistics.service.LoginLogService;
import com.example.logistics.service.OperationLogBackupService;
import com.example.logistics.service.OperationLogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/logs")
@PreAuthorize("hasAuthority('SYSTEM_MANAGE')")
public class LogController {
    private final OperationLogService operationLogService;
    private final LoginLogService loginLogService;
    private final OperationLogBackupService operationLogBackupService;
    private final LogBackupService logBackupService;
    private final LoggingSystem loggingSystem;

    @Value("${logging.file.path:logs}")
    private String logDir;

    public LogController(OperationLogService operationLogService, LoginLogService loginLogService, OperationLogBackupService operationLogBackupService, LogBackupService logBackupService, LoggingSystem loggingSystem) {
        this.operationLogService = operationLogService;
        this.loginLogService = loginLogService;
        this.operationLogBackupService = operationLogBackupService;
        this.logBackupService = logBackupService;
        this.loggingSystem = loggingSystem;
    }

    @GetMapping("/operations")
    public ApiResponse<List<OperationLog>> listOperations(@RequestParam(value = "username", required = false) String username,
                                                          @RequestParam(value = "action", required = false) String action,
                                                          @RequestParam(value = "startTime", required = false) String startTime,
                                                          @RequestParam(value = "endTime", required = false) String endTime) {
        var q = operationLogService.lambdaQuery();
        q.like(username != null && !username.isBlank(), OperationLog::getUsername, username);
        q.like(action != null && !action.isBlank(), OperationLog::getAction, action);
        q.ge(startTime != null && !startTime.isBlank(), OperationLog::getOperationTime, startTime);
        q.le(endTime != null && !endTime.isBlank(), OperationLog::getOperationTime, endTime);
        q.orderByDesc(OperationLog::getId);
        q.last("limit 1000");
        return ApiResponse.ok(q.list());
    }

    @GetMapping("/logins")
    public ApiResponse<List<LoginLog>> listLogins(@RequestParam(value = "username", required = false) String username,
                                                  @RequestParam(value = "startTime", required = false) String startTime,
                                                  @RequestParam(value = "endTime", required = false) String endTime) {
        var q = loginLogService.lambdaQuery();
        q.like(username != null && !username.isBlank(), LoginLog::getUsername, username);
        q.ge(startTime != null && !startTime.isBlank(), LoginLog::getLoginTime, startTime);
        q.le(endTime != null && !endTime.isBlank(), LoginLog::getLoginTime, endTime);
        q.orderByDesc(LoginLog::getId);
        q.last("limit 1000");
        return ApiResponse.ok(q.list());
    }

    @PostMapping("/operations/backup")
    public ApiResponse<Integer> backupOperationLogs() {
        int count = logBackupService.backupOperationLogs();
        return ApiResponse.ok(count);
    }

    @PutMapping("/operations/{id}/note")
    public ApiResponse<Void> setOperationNote(@PathVariable Long id, @RequestBody LogNoteRequest request) {
        OperationLog log = operationLogService.getById(id);
        if (log == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        String note = request == null ? null : request.getNote();
        if (note != null && note.length() > 256) {
            note = note.substring(0, 256);
        }
        log.setNote(note);
        operationLogService.updateById(log);
        return ApiResponse.ok(null);
    }

    @GetMapping("/operations/backups")
    public ApiResponse<List<OperationLogBackup>> listOperationBackups(@RequestParam(value = "username", required = false) String username,
                                                                      @RequestParam(value = "action", required = false) String action,
                                                                      @RequestParam(value = "startTime", required = false) String startTime,
                                                                      @RequestParam(value = "endTime", required = false) String endTime) {
        var q = operationLogBackupService.lambdaQuery();
        q.like(username != null && !username.isBlank(), OperationLogBackup::getUsername, username);
        q.like(action != null && !action.isBlank(), OperationLogBackup::getAction, action);
        q.ge(startTime != null && !startTime.isBlank(), OperationLogBackup::getOperationTime, startTime);
        q.le(endTime != null && !endTime.isBlank(), OperationLogBackup::getOperationTime, endTime);
        q.orderByDesc(OperationLogBackup::getId);
        q.last("limit 1000");
        return ApiResponse.ok(q.list());
    }

    @GetMapping("/settings/auto-backup")
    public ApiResponse<Map<String, Object>> getAutoBackupSetting() {
        Map<String, Object> data = new HashMap<>();
        data.put("enabled", logBackupService.isAutoBackupEnabled());
        return ApiResponse.ok(data);
    }

    @PutMapping("/settings/auto-backup")
    public ApiResponse<Void> setAutoBackupSetting(@RequestBody AutoBackupSettingRequest request) {
        if (request == null || request.getEnabled() == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        logBackupService.setAutoBackupEnabled(request.getEnabled());
        return ApiResponse.ok(null);
    }

    @PutMapping("/settings/level")
    public ApiResponse<Void> setLogLevel(@RequestBody LogLevelRequest request) {
        if (request == null || request.getLogger() == null || request.getLogger().isBlank() || request.getLevel() == null || request.getLevel().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        String logger = request.getLogger().trim();
        String levelRaw = request.getLevel().trim().toUpperCase();
        LogLevel level;
        try {
            level = LogLevel.valueOf(levelRaw);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "不支持的日志级别");
        }
        loggingSystem.setLogLevel(logger, level);
        return ApiResponse.ok(null);
    }

    @GetMapping("/system/files")
    public ApiResponse<List<Map<String, Object>>> listSystemLogFiles() {
        Path dir = Paths.get(logDir).toAbsolutePath().normalize();
        if (!Files.exists(dir) || !Files.isDirectory(dir)) {
            return ApiResponse.ok(List.of());
        }
        try (var s = Files.list(dir)) {
            List<Map<String, Object>> files = s
                    .filter(p -> Files.isRegularFile(p))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .limit(50)
                    .map(p -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("name", p.getFileName().toString());
                        m.put("size", p.toFile().length());
                        m.put("lastModified", p.toFile().lastModified());
                        return m;
                    })
                    .collect(Collectors.toList());
            return ApiResponse.ok(files);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "读取日志目录失败");
        }
    }

    @GetMapping("/system/download")
    public ResponseEntity<byte[]> downloadSystemLog(@RequestParam("name") String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        if (name.contains("/") || name.contains("\\") || name.contains("..")) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "文件名不合法");
        }
        Path dir = Paths.get(logDir).toAbsolutePath().normalize();
        Path file = dir.resolve(name).normalize();
        if (!file.startsWith(dir)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "文件名不合法");
        }
        if (!Files.exists(file) || !Files.isRegularFile(file)) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "文件不存在");
        }
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR.getCode(), "读取文件失败");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }
}
