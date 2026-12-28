package com.thesis.backend.mapper.history;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.history.response.ActionHistoryResponse;
import com.thesis.backend.entity.history.ActionHistory;

/** Đổi dòng nhật ký trong database thành dạng trả về cho giao diện. */
@Mapper(componentModel = "spring")
public interface ActionHistoryMapper {
    @Mapping(target = "accountPhone", source = "account.phone")
    @Mapping(target = "shopName", source = "shop.name")
    ActionHistoryResponse toResponse(ActionHistory actionHistory);

    List<ActionHistoryResponse> toResponses(List<ActionHistory> actionHistories);
}
