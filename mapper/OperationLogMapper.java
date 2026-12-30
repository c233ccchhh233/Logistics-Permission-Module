package com.example.logistics.infra.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.logistics.domain.entity.OperationLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {
}
