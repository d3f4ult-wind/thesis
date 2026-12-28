package com.thesis.backend.dto.excel.request;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Các dòng Excel sau khi người dùng xem lại và sửa trên màn hình, gửi lên để kiểm tra hoặc lưu. */
@Data
public class ExcelImportRequest {
    @NotEmpty(message = ErrorMessage.EXCEL_EMPTY_ROWS)
    @Size(max = 1000, message = ErrorMessage.EXCEL_TOO_MANY_ROWS)
    @JsonProperty("rows")
    private List<@NotNull(message = ErrorMessage.EXCEL_INVALID_ROW) @Valid ExcelRowRequest> rows;

    /** Mã của lần nhập này, bắt buộc khi lưu. Bấm Lưu hai lần thì lần sau bị từ chối. */
    @JsonProperty("client_request_id")
    private UUID clientRequestId;
}
