package com.example.logistics.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.logistics.domain.entity.OperationLogBackup;
import com.example.logistics.infra.mapper.OperationLogBackupMapper;
import com.example.logistics.service.OperationLogBackupService;
import org.springframework.stereotype.Service;

@Service
public class OperationLogBackupServiceImpl extends ServiceImpl<OperationLogBackupMapper, OperationLogBackup> implements OperationLogBackupService {
}

