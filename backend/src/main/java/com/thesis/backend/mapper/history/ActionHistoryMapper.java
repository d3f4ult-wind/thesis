package com.thesis.backend.mapper.history;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.thesis.backend.dto.history.response.ActionHistoryResponse;
import com.thesis.backend.entity.history.ActionHistory;

@Mapper(componentModel = "spring")
public interface ActionHistoryMapper {
    @Mapping(target = "accountName", source = "account.name")
    @Mapping(target = "accountPhone", source = "account.phone")
    ActionHistoryResponse toResponse(ActionHistory actionHistory);

    List<ActionHistoryResponse> toResponses(List<ActionHistory> actionHistories);
}
