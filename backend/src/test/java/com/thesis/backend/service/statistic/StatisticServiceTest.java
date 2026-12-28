package com.thesis.backend.service.statistic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.dto.sale.request.SaleOrderCancelRequest;
import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.statistic.response.StatisticRevenueResponse;
import com.thesis.backend.dto.statistic.response.StatisticSlowProductResponse;
import com.thesis.backend.service.sale.SaleOrderService;
import com.thesis.backend.shared.enums.EStatisticPeriod;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.support.DatabaseTest;

/** Doanh thu, lãi gộp, hàng bán chậm: con số trên màn hình phải đúng với các đơn đã bán. */
class StatisticServiceTest extends DatabaseTest {
    @Autowired
    private StatisticService _statisticService;
    @Autowired
    private SaleOrderService _saleOrderService;

    private final LocalDate _today = LocalDate.now(SpecificationBuilder.VN_ZONE);
    private TestShop _shop;
    private ProductResponse _tile;
    private ProductResponse _shower;

    @BeforeEach
    void setUp() {
        _shop = createShop();
        _tile = createProduct(_shop, "Gạch lát nền", 180_000, 140_000, "20.5");
        _shower = createProduct(_shop, "Vòi sen", 500_000, 380_000, "5");
    }

    @Test
    @DisplayName("Doanh thu tính cả phần khách còn nợ, không tính đơn đã huỷ. Lãi gộp = doanh thu - giá nhập")
    void sumsRevenue() {
        SaleOrderCreateRequest first = order(line(_tile, "2.5"), line(_shower, "1"));
        first.setDiscount(50_000L);
        first.setPaidAmount(400_000L);
        _saleOrderService.create(_shop.staff(), _shop.id(), first);
        UUID cancelled = _saleOrderService.create(_shop.staff(), _shop.id(), order(line(_shower, "2"))).getId();
        _saleOrderService.cancel(_shop.owner(), _shop.id(), cancelled, new SaleOrderCancelRequest());

        StatisticRevenueResponse revenue = _statisticService.getRevenue(_shop.owner(), _shop.id(), _today, _today,
                null);

        // 2,5 x 180.000 + 500.000 - 50.000 = 900.000. Giá nhập 2,5 x 140.000 + 380.000 = 730.000
        assertThat(revenue.getSummary().getOrderCount()).isEqualTo(1);
        assertThat(revenue.getSummary().getRevenue()).isEqualTo(900_000);
        assertThat(revenue.getSummary().getCost()).isEqualTo(730_000);
        assertThat(revenue.getSummary().getProfit()).isEqualTo(170_000);
        assertThat(revenue.getPaidAmount()).isEqualTo(400_000);
        assertThat(revenue.getDebtAmount()).isEqualTo(500_000);
    }

    @Test
    @DisplayName("Xem theo tuần: tuần bắt đầu từ thứ Hai, cộng các tuần lại bằng tổng")
    void groupsByWeek() {
        _saleOrderService.create(_shop.staff(), _shop.id(), order(line(_shower, "1")));

        StatisticRevenueResponse revenue = _statisticService.getRevenue(_shop.owner(), _shop.id(),
                _today.minusDays(20), _today, EStatisticPeriod.WEEK);

        assertThat(revenue.getDetails().stream().skip(1))
                .allMatch(week -> week.getFromDate().getDayOfWeek() == DayOfWeek.MONDAY);
        assertThat(revenue.getDetails().stream().mapToLong(week -> week.getRevenue()).sum()).isEqualTo(500_000);
    }

    @Test
    @DisplayName("Hàng bán chậm: còn hàng mà 30 ngày không bán được, món mới thêm thì chưa tính")
    void findsSlowProducts() {
        // Giả như vòi sen thêm vào từ 40 ngày trước và chưa bán được cái nào, còn gạch thì mới thêm hôm nay
        _jdbcTemplate.update("UPDATE product SET created_at = NOW() - INTERVAL '40 days' WHERE id = ?",
                _shower.getId());
        assertThat(_statisticService.getSlowProducts(_shop.owner(), _shop.id(), 30))
                .extracting(StatisticSlowProductResponse::getProductName, StatisticSlowProductResponse::getStockValue)
                .containsExactly(tuple("Vòi sen", 5 * 380_000L));

        _saleOrderService.create(_shop.staff(), _shop.id(), order(line(_shower, "1")));
        assertThat(_statisticService.getSlowProducts(_shop.owner(), _shop.id(), 30)).isEmpty();
    }

    @Test
    @DisplayName("Nhân viên và quản trị viên đều không xem được doanh thu")
    void hidesRevenue() {
        assertFails(HttpStatus.FORBIDDEN,
                () -> _statisticService.getRevenue(_shop.staff(), _shop.id(), _today, _today, null));
        assertFails(HttpStatus.FORBIDDEN,
                () -> _statisticService.getRevenue(admin(), _shop.id(), _today, _today, null));
        assertFails(HttpStatus.FORBIDDEN, () -> _statisticService.getSlowProducts(_shop.staff(), _shop.id(), 30));
    }
}
