package com.thesis.backend.mapper.errorlog;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.errorlog.response.ErrorLogResponse;
import com.thesis.backend.entity.errorlog.ErrorLog;

/** Đổi dòng nhật ký lỗi trong database thành dạng trả về cho giao diện. */
@Mapper(componentModel = "spring")
public interface ErrorLogMapper {
    @Mapping(target = "accountName", source = "account.name")
    ErrorLogResponse toResponse(ErrorLog errorLog);

    List<ErrorLogResponse> toResponses(List<ErrorLog> errorLogs);
}
