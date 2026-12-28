package com.thesis.backend.dto.history.response;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.enums.ETypeReference;

import lombok.*;

/** Một dòng nhật ký thao tác trả về cho giao diện. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ActionHistoryResponse {
    @JsonProperty("id")
    private UUID id;

    /** Tên người làm lúc đó. */
    @JsonProperty("account_name")
    private String accountName;

    @JsonProperty("account_phone")
    private String accountPhone;

    @JsonProperty("shop_name")
    private String shopName;

    @JsonProperty("type")
    private ETypeReference type;

    @JsonProperty("reference_id")
    private UUID referenceId;

    @JsonProperty("action")
    private String action;

    @JsonProperty("detail")
    private String detail;

    @JsonProperty("created_at")
    private OffsetDateTime createdAt;
}
