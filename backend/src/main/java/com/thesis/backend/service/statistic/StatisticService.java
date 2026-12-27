package com.thesis.backend.service.statistic;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.statistic.response.*;
import com.thesis.backend.mapper.statistic.StatisticMapper;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.statistic.StatisticRepository;
import com.thesis.backend.repository.statistic.StatisticRepository.DetailRow;
import com.thesis.backend.repository.statistic.StatisticRepository.StatusRow;
import com.thesis.backend.repository.statistic.StatisticRepository.TimeRow;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ESaleOrderStatus;
import com.thesis.backend.shared.enums.EStatisticPeriod;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.PagingRequest;
import com.thesis.backend.shared.filter.SortItem;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class StatisticService {
    private final StatisticRepository _statisticRepository;
    private final ShopRepository _shopRepository;
    private final StatisticMapper _statisticMapper;

    @Transactional(readOnly = true)
    public StatisticRevenueResponse getRevenue(UserHeader user, UUID shopId, LocalDate fromDate, LocalDate toDate) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        StatisticServiceExtension.checkDates(fromDate, toDate);

        OffsetDateTime from = StatisticServiceExtension.toStart(fromDate);
        OffsetDateTime to = StatisticServiceExtension.toEnd(toDate);
        LocalDate previousFromDate = StatisticServiceExtension.toPreviousFromDate(fromDate, toDate);
        EStatisticPeriod period = StatisticServiceExtension.resolvePeriod(fromDate, toDate);

        return StatisticRevenueResponse.builder()
                .period(period)
                .previousFromDate(previousFromDate)
                .previousToDate(fromDate.minusDays(1))
                .summary(_statisticMapper.toSummaryResponse(_statisticRepository.getTotal(shopId, from, to)))
                .previousSummary(_statisticMapper.toSummaryResponse(_statisticRepository.getTotal(shopId,
                        StatisticServiceExtension.toStart(previousFromDate), from)))
                .details(StatisticServiceExtension.toDetails(_statisticMapper,
                        _statisticRepository.getDetails(shopId, from, to, period.name()), period, fromDate, toDate))
                .statuses(StatisticServiceExtension.toStatuses(_statisticRepository.getStatuses(shopId, from, to)))
                .build();
    }

    @Transactional(readOnly = true)
    public PagedResponse<StatisticProductResponse> searchProducts(UserHeader user, UUID shopId,
            TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        StatisticServiceExtension.checkDates(request.getFromDate(), request.getToDate());

        SortItem sort = StatisticServiceExtension.resolveProductSort(request.getSort());
        return PagedResponse.of(_statisticRepository.searchProducts(shopId,
                StatisticServiceExtension.toStart(request.getFromDate()),
                StatisticServiceExtension.toEnd(request.getToDate()),
                StatisticServiceExtension.toPattern(request.getKeyword()), sort.getName(),
                sort.getDirection() == Sort.Direction.DESC ? -1 : 1,
                StatisticServiceExtension.toPageable(request)), _statisticMapper::toProductResponses);
    }

    @Transactional(readOnly = true)
    public List<StatisticCategoryResponse> getCategories(UserHeader user, UUID shopId, LocalDate fromDate,
            LocalDate toDate) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        StatisticServiceExtension.checkDates(fromDate, toDate);

        return _statisticMapper.toCategoryResponses(_statisticRepository.getCategories(shopId,
                StatisticServiceExtension.toStart(fromDate), StatisticServiceExtension.toEnd(toDate)));
    }

    @Transactional(readOnly = true)
    public PagedResponse<StatisticStockAlertResponse> searchStockAlerts(UserHeader user, UUID shopId,
            TableFilterRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return PagedResponse.of(_statisticRepository.searchStockAlerts(shopId,
                StatisticServiceExtension.toPattern(request.getKeyword()),
                StatisticServiceExtension.toPageable(request)), _statisticMapper::toStockAlertResponses);
    }

    @Transactional(readOnly = true)
    public List<StatisticAccountResponse> getAccounts(UserHeader user, UUID shopId, LocalDate fromDate,
            LocalDate toDate) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        StatisticServiceExtension.checkDates(fromDate, toDate);

        return _statisticMapper.toAccountResponses(_statisticRepository.getAccounts(shopId,
                StatisticServiceExtension.toStart(fromDate), StatisticServiceExtension.toEnd(toDate)));
    }

    @Transactional(readOnly = true)
    public StatisticTimeResponse getTimes(UserHeader user, UUID shopId, LocalDate fromDate, LocalDate toDate) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        StatisticServiceExtension.checkDates(fromDate, toDate);

        List<TimeRow> rows = _statisticRepository.getTimes(shopId, StatisticServiceExtension.toStart(fromDate),
                StatisticServiceExtension.toEnd(toDate));
        return StatisticTimeResponse.builder()
                .hours(StatisticServiceExtension.toTimeSlots(rows, TimeRow::getHour, 0, 23))
                .weekdays(StatisticServiceExtension.toTimeSlots(rows, TimeRow::getWeekday, 1, 7))
                .build();
    }

    public static class StatisticServiceExtension {
        private static final int MIN_YEAR = 1;
        private static final int MAX_YEAR = 9999;
        private static final int MAX_DAY_PERIOD_MONTHS = 2;
        private static final int MAX_MONTH_PERIOD_MONTHS = 24;
        private static final Set<String> PRODUCT_SORTS = Set.of("order_count", "quantity", "revenue", "profit",
                "margin");

        private StatisticServiceExtension() {
        }

        public static void checkDates(LocalDate fromDate, LocalDate toDate) {
            if (fromDate == null || toDate == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.STATISTIC_EMPTY_DATE);
            }
            if (toDate.isBefore(fromDate)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_DATE_RANGE);
            }
            if (fromDate.getYear() < MIN_YEAR || toDate.getYear() > MAX_YEAR) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.STATISTIC_INVALID_DATE);
            }
        }

        public static LocalDate toPreviousFromDate(LocalDate fromDate, LocalDate toDate) {
            LocalDate previousFromDate = fromDate.minusDays(ChronoUnit.DAYS.between(fromDate, toDate) + 1);
            LocalDate minDate = LocalDate.of(MIN_YEAR, 1, 1);
            return previousFromDate.isBefore(minDate) ? minDate : previousFromDate;
        }

        public static OffsetDateTime toStart(LocalDate date) {
            return date.atStartOfDay(SpecificationBuilder.VN_ZONE).toOffsetDateTime();
        }

        public static OffsetDateTime toEnd(LocalDate date) {
            return toStart(date.plusDays(1));
        }

        public static EStatisticPeriod resolvePeriod(LocalDate fromDate, LocalDate toDate) {
            LocalDate end = toDate.plusDays(1);
            if (!end.isAfter(fromDate.plusMonths(MAX_DAY_PERIOD_MONTHS))) {
                return EStatisticPeriod.DAY;
            }
            return end.isAfter(fromDate.plusMonths(MAX_MONTH_PERIOD_MONTHS))
                    ? EStatisticPeriod.YEAR
                    : EStatisticPeriod.MONTH;
        }

        public static LocalDate toPeriodStart(LocalDate date, EStatisticPeriod period) {
            return switch (period) {
                case DAY -> date;
                case MONTH -> date.withDayOfMonth(1);
                case YEAR -> date.withDayOfYear(1);
            };
        }

        public static LocalDate toNextPeriod(LocalDate start, EStatisticPeriod period) {
            return switch (period) {
                case DAY -> start.plusDays(1);
                case MONTH -> start.plusMonths(1);
                case YEAR -> start.plusYears(1);
            };
        }

        public static List<StatisticDetailResponse> toDetails(StatisticMapper statisticMapper, List<DetailRow> rows,
                EStatisticPeriod period, LocalDate fromDate, LocalDate toDate) {
            Map<LocalDate, DetailRow> rowsByStart = rows.stream()
                    .collect(Collectors.toMap(row -> LocalDate.parse(row.getStartDate()), Function.identity()));
            List<StatisticDetailResponse> details = new ArrayList<>();
            LocalDate start = toPeriodStart(fromDate, period);
            while (!start.isAfter(toDate)) {
                LocalDate next = toNextPeriod(start, period);
                LocalDate detailFrom = start.isBefore(fromDate) ? fromDate : start;
                LocalDate detailTo = next.isAfter(toDate) ? toDate : next.minusDays(1);
                DetailRow row = rowsByStart.get(start);
                details.add(row == null
                        ? new StatisticDetailResponse(detailFrom, detailTo, 0L, 0L, 0L, 0L, 0L, 0L)
                        : statisticMapper.toDetailResponse(row, detailFrom, detailTo));
                start = next;
            }
            return details;
        }

        public static List<StatisticStatusResponse> toStatuses(List<StatusRow> rows) {
            Map<Integer, Long> counts = rows.stream()
                    .collect(Collectors.toMap(StatusRow::getStatus, StatusRow::getOrderCount));
            return Arrays.stream(ESaleOrderStatus.values())
                    .map(status -> new StatisticStatusResponse(status, counts.getOrDefault(status.getValue(), 0L)))
                    .toList();
        }

        public static List<StatisticTimeSlotResponse> toTimeSlots(List<TimeRow> rows,
                Function<TimeRow, Integer> getValue, int first, int last) {
            Map<Integer, List<TimeRow>> rowsByValue = rows.stream().collect(Collectors.groupingBy(getValue));
            return IntStream.rangeClosed(first, last)
                    .mapToObj(value -> {
                        List<TimeRow> slotRows = rowsByValue.getOrDefault(value, List.of());
                        return new StatisticTimeSlotResponse(value,
                                slotRows.stream().mapToLong(TimeRow::getOrderCount).sum(),
                                slotRows.stream().mapToLong(TimeRow::getRevenue).sum());
                    })
                    .toList();
        }

        public static SortItem resolveProductSort(SortItem sort) {
            if (sort == null) {
                SortItem defaultSort = new SortItem();
                defaultSort.setName("revenue");
                defaultSort.setDirection(Sort.Direction.DESC);
                return defaultSort;
            }
            if (!PRODUCT_SORTS.contains(sort.getName())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_SORT);
            }
            return sort;
        }

        public static String toPattern(String keyword) {
            return SpecificationBuilder.toContainPattern(keyword == null ? "" : keyword.trim());
        }

        public static Pageable toPageable(PagingRequest request) {
            return PageRequest.of(request.getPageIndex() - 1, request.getPageSize());
        }
    }
}
