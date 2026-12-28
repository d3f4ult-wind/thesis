package com.thesis.backend.mapper.statistic;

import java.time.LocalDate;
import java.util.List;

import org.mapstruct.Mapper;

import com.thesis.backend.dto.statistic.response.*;
import com.thesis.backend.repository.statistic.StatisticRepository.AccountRow;
import com.thesis.backend.repository.statistic.StatisticRepository.CategoryRow;
import com.thesis.backend.repository.statistic.StatisticRepository.ProductRow;
import com.thesis.backend.repository.statistic.StatisticRepository.StockAlertRow;
import com.thesis.backend.repository.statistic.StatisticRepository.TotalRow;

/** Đổi kết quả câu SQL thống kê thành dạng trả về cho giao diện. */
@Mapper(componentModel = "spring")
public interface StatisticMapper {
    StatisticSummaryResponse toSummaryResponse(TotalRow row);

    StatisticDetailResponse toDetailResponse(TotalRow row, LocalDate fromDate, LocalDate toDate);

    List<StatisticProductResponse> toProductResponses(List<ProductRow> rows);

    List<StatisticCategoryResponse> toCategoryResponses(List<CategoryRow> rows);

    List<StatisticAccountResponse> toAccountResponses(List<AccountRow> rows);

    List<StatisticStockAlertResponse> toStockAlertResponses(List<StockAlertRow> rows);
}
