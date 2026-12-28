package com.thesis.backend.service.product;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.thesis.backend.dto.product.request.ProductActiveRequest;
import com.thesis.backend.dto.product.request.ProductCreateRequest;
import com.thesis.backend.dto.product.request.ProductUpdateRequest;
import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.filter.SortItem;
import com.thesis.backend.shared.filter.TableFilterRequest;
import com.thesis.backend.support.DatabaseTest;

/** Sản phẩm: tìm kiếm, che giá nhập với nhân viên, hai người cùng sửa giá, ngừng kinh doanh. */
class ProductServiceTest extends DatabaseTest {
    private TestShop _shop;
    private ProductResponse _tile;

    @BeforeEach
    void setUp() {
        _shop = createShop();
        _tile = createProduct(_shop, "Gạch lát nền 60x60 bóng kính", 320_000, 248_000, "20");
        createProduct(_shop, "Đèn LED tuýp 1m2", 95_000, 75_000, "10");
    }

    private List<String> search(UserHeader user, String keyword) {
        TableFilterRequest request = new TableFilterRequest();
        request.setKeyword(keyword);
        return _productService.search(user, _shop.id(), request).getItems().stream()
                .map(ProductResponse::getName)
                .toList();
    }

    /** Dữ liệu của form sửa: mọi ô giữ nguyên như lúc mở form. */
    private static ProductUpdateRequest openForm(ProductResponse product) {
        ProductUpdateRequest request = new ProductUpdateRequest();
        request.setName(product.getName());
        request.setCode(product.getCode());
        request.setUnitName(product.getUnitName());
        request.setSalePrice(product.getSalePrice());
        request.setCostPrice(product.getCostPrice());
        request.setExpectedSalePrice(product.getSalePrice());
        request.setExpectedCostPrice(product.getCostPrice());
        return request;
    }

    private void updateActive(boolean isActive, UUID... ids) {
        ProductActiveRequest request = new ProductActiveRequest();
        request.setIds(Set.of(ids));
        request.setIsActive(isActive);
        _productService.updateActive(_shop.owner(), _shop.id(), request);
    }

    @Test
    @DisplayName("Tìm không dấu, gõ tắt vài chữ vẫn ra, chữ không có thì không ra")
    void searchesByWords() {
        assertThat(search(_shop.staff(), "gach 60")).containsExactly("Gạch lát nền 60x60 bóng kính");
        assertThat(search(_shop.staff(), "  ĐÈN   led ")).containsExactly("Đèn LED tuýp 1m2");
        assertThat(search(_shop.staff(), _tile.getCode())).containsExactly("Gạch lát nền 60x60 bóng kính");
        assertThat(search(_shop.staff(), "gach led")).isEmpty();
        // Dấu % là ký tự đặc biệt trong SQL ("chữ gì cũng được"), gõ vào phải hiểu là dấu % thật
        assertThat(search(_shop.staff(), "%")).isEmpty();
    }

    @Test
    @DisplayName("Nhân viên không nhận được giá nhập, cũng không sắp xếp theo giá nhập để đoán")
    void hidesCostPriceFromStaff() {
        TableFilterRequest request = new TableFilterRequest();
        assertThat(_productService.search(_shop.staff(), _shop.id(), request).getItems())
                .allSatisfy(product -> assertThat(product.getCostPrice()).isNull());
        assertThat(_productService.search(_shop.owner(), _shop.id(), request).getItems())
                .allSatisfy(product -> assertThat(product.getCostPrice()).isNotNull());

        SortItem sort = new SortItem();
        sort.setName("cost_price");
        request.setSort(sort);
        assertFails(HttpStatus.FORBIDDEN, () -> _productService.search(_shop.staff(), _shop.id(), request));
        assertFails(HttpStatus.FORBIDDEN, () -> _productService.get(_shop.staff(), _shop.id(), _tile.getId()));
    }

    @Test
    @DisplayName("Form mở từ trước, có người vừa đổi giá: lưu bị từ chối, giá mới không bị đè")
    void rejectsStalePrice() {
        ProductUpdateRequest openedEarly = openForm(_tile);
        openedEarly.setName("Gạch lát nền 60x60");

        ProductUpdateRequest other = openForm(_tile);
        other.setSalePrice(335_000L);
        _productService.update(_shop.owner(), _shop.id(), _tile.getId(), other);

        assertFails(HttpStatus.CONFLICT,
                () -> _productService.update(_shop.owner(), _shop.id(), _tile.getId(), openedEarly));
        assertThat(_productService.get(_shop.owner(), _shop.id(), _tile.getId()).getProduct().getSalePrice())
                .isEqualTo(335_000);
    }

    @Test
    @DisplayName("Đổi giá thì nhật ký ghi giá cũ và giá mới")
    void logsPriceChange() {
        ProductUpdateRequest request = openForm(_tile);
        request.setSalePrice(335_000L);
        _productService.update(_shop.owner(), _shop.id(), _tile.getId(), request);

        String detail = _jdbcTemplate.queryForObject(
                "SELECT detail FROM action_history WHERE reference_id = ? AND action = 'Đổi giá'", String.class,
                _tile.getId());
        assertThat(detail).contains("320.000").contains("335.000");
    }

    @Test
    @DisplayName("Ngừng sản phẩm gốc thì biến thể ngừng theo; mở biến thể khi gốc còn ngừng thì bị từ chối")
    void deactivatesVariantsWithParent() {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setParentId(_tile.getId());
        request.setName("Gạch lát nền 60x60 - vân mây");
        request.setSalePrice(330_000L);
        request.setCostPrice(250_000L);
        UUID variantId = _productService.create(_shop.owner(), _shop.id(), request).getId();

        updateActive(false, _tile.getId());
        assertThat(isActive(_tile.getId())).isFalse();
        assertThat(isActive(variantId)).isFalse();
        assertFails(HttpStatus.CONFLICT, () -> updateActive(true, variantId));

        updateActive(true, _tile.getId());
        assertThat(isActive(_tile.getId())).isTrue();
        assertThat(isActive(variantId)).isFalse();
        updateActive(true, variantId);
        assertThat(isActive(variantId)).isTrue();
    }

    @Test
    @DisplayName("Nhân viên không thêm, không sửa, không ngừng được sản phẩm")
    void rejectsStaffChanges() {
        assertFails(HttpStatus.FORBIDDEN,
                () -> _productService.update(_shop.staff(), _shop.id(), _tile.getId(), openForm(_tile)));
        ProductActiveRequest request = new ProductActiveRequest();
        request.setIds(Set.of(_tile.getId()));
        request.setIsActive(false);
        assertFails(HttpStatus.FORBIDDEN, () -> _productService.updateActive(_shop.staff(), _shop.id(), request));
        assertThat(isActive(_tile.getId())).isTrue();
    }

    private Boolean isActive(UUID productId) {
        return _jdbcTemplate.queryForObject("SELECT is_active FROM product WHERE id = ?", Boolean.class, productId);
    }
}
