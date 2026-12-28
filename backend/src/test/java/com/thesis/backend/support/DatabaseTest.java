package com.thesis.backend.support;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.account.request.AccountCreateRequest;
import com.thesis.backend.dto.product.request.ProductCreateRequest;
import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.dto.sale.request.SaleOrderCreateRequest;
import com.thesis.backend.dto.sale.request.SaleOrderProductRequest;
import com.thesis.backend.dto.shop.request.ShopAccountRoleRequest;
import com.thesis.backend.dto.shop.request.ShopCreateRequest;
import com.thesis.backend.entity.account.Account;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.service.account.AdminService;
import com.thesis.backend.service.product.ProductService;
import com.thesis.backend.service.shop.ShopService;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EPaymentMethod;

/**
 * LỚP CHA của các test cần database thật. Test nào "extends DatabaseTest" là có sẵn một quán để thử:
 * một chủ, một nhân viên, và các hàm tạo sản phẩm, tạo đơn cho gọn.
 *
 * Vì sao thử trên PostgreSQL thật chứ không giả lập: chuyện "hai người cùng bấm một lúc" và các luật CHECK, trigger
 * chỉ có thật ở database thật.
 *
 * Trước khi chạy phải bật PostgreSQL và Redis: docker compose --env-file .env.development up -d
 * Rồi chạy: ./mvnw test
 */
@SpringBootTest
@ContextConfiguration(initializers = TestDatabaseInitializer.class)
@Import(DatabaseTest.CleanDatabaseConfig.class)
public abstract class DatabaseTest {
    /** Số điện thoại phải khác nhau, nên mỗi tài khoản lấy số tiếp theo. */
    private static final AtomicInteger PHONE = new AtomicInteger(910000000);

    protected static final String OWNER_PASSWORD = "chu quan mat khau";
    protected static final String STAFF_PASSWORD = "nhan vien mat khau";
    protected static final String OWNER_PIN = "2580";
    protected static final String STAFF_PIN = "3691";

    @Autowired
    protected AdminService _adminService;
    @Autowired
    protected ShopService _shopService;
    @Autowired
    protected ProductService _productService;
    @Autowired
    protected AccountRepository _accountRepository;
    /** Gõ thẳng câu SQL, dùng để xem database lưu gì và thử phá luật của database. */
    @Autowired
    protected JdbcTemplate _jdbcTemplate;

    /** Một quán để thử. "record" là lớp chỉ chứa dữ liệu. */
    protected record TestShop(UUID id, UserHeader owner, UserHeader staff) {
    }

    /** Dọn sạch database test và ngăn Redis của test, đúng một lần cho cả lượt chạy. */
    @TestConfiguration
    static class CleanDatabaseConfig {
        @Bean
        FlywayMigrationStrategy cleanMigrateStrategy() {
            return (Flyway flyway) -> {
                flyway.clean();
                flyway.migrate();
            };
        }

        /** Xoá vé và bộ đếm gõ sai còn sót từ lần chạy trước, nếu không thì lần này bị khoá đăng nhập ngay từ đầu. */
        @Bean
        InitializingBean cleanRedis(RedisConnectionFactory connectionFactory) {
            return () -> {
                try (RedisConnection connection = connectionFactory.getConnection()) {
                    connection.serverCommands().flushDb();
                }
            };
        }
    }

    protected UserHeader admin() {
        return toUser(_accountRepository.findByPhone("0900000000").orElseThrow());
    }

    protected static UserHeader toUser(Account account) {
        return UserHeader.builder()
                .id(account.getId().toString())
                .name(account.getName())
                .phone(account.getPhone())
                .isAdmin(account.getIsAdmin())
                .isActive(account.getIsActive())
                .build();
    }

    protected UserHeader createAccount(String name, String password, String pin) {
        AccountCreateRequest request = new AccountCreateRequest();
        request.setName(name);
        request.setPhone("0" + PHONE.incrementAndGet());
        request.setPassword(password);
        request.setPin(pin);
        UUID id = _adminService.create(admin(), request).getId();
        return toUser(_accountRepository.findById(id).orElseThrow());
    }

    /** Tạo quán mới có một chủ và một nhân viên. Mỗi test dùng quán riêng nên không ảnh hưởng nhau. */
    protected TestShop createShop() {
        UserHeader owner = createAccount("Bố", OWNER_PASSWORD, OWNER_PIN);
        UserHeader staff = createAccount("Nhân viên", STAFF_PASSWORD, STAFF_PIN);
        ShopCreateRequest request = new ShopCreateRequest();
        request.setName("Quán thử");
        request.setAccounts(List.of(toRole(owner, "11"), toRole(staff, "01")));
        return new TestShop(_shopService.create(admin(), request).getId(), owner, staff);
    }

    private static ShopAccountRoleRequest toRole(UserHeader user, String roleCode) {
        ShopAccountRoleRequest role = new ShopAccountRoleRequest();
        role.setAccountId(UUID.fromString(user.getId()));
        role.setRoleCode(roleCode);
        return role;
    }

    /** Tạo sản phẩm. Số lượng viết dạng chữ ("20.5") vì new BigDecimal(20.5) có thể ra 20.4999. */
    protected ProductResponse createProduct(TestShop shop, String name, long salePrice, long costPrice, String stock) {
        ProductCreateRequest request = new ProductCreateRequest();
        request.setName(name);
        request.setSalePrice(salePrice);
        request.setCostPrice(costPrice);
        request.setStock(new BigDecimal(stock));
        request.setHasStock(true);
        request.setUnitName("cái");
        return _productService.create(shop.owner(), shop.id(), request);
    }

    protected BigDecimal getStock(UUID productId) {
        return _jdbcTemplate.queryForObject("SELECT COALESCE(SUM(amount), 0) FROM stock WHERE product_id = ?",
                BigDecimal.class, productId);
    }

    protected static SaleOrderProductRequest line(ProductResponse product, String quantity) {
        return line(product, quantity, product.getSalePrice());
    }

    protected static SaleOrderProductRequest line(ProductResponse product, String quantity, long unitPrice) {
        SaleOrderProductRequest request = new SaleOrderProductRequest();
        request.setProductId(product.getId());
        request.setProductQuantity(new BigDecimal(quantity));
        request.setProductUnitPrice(unitPrice);
        return request;
    }

    /** Dữ liệu của một lần bấm Xác nhận, khách chưa trả đồng nào. */
    protected static SaleOrderCreateRequest order(SaleOrderProductRequest... lines) {
        SaleOrderCreateRequest request = new SaleOrderCreateRequest();
        request.setProducts(new ArrayList<>(List.of(lines)));
        request.setDiscount(0L);
        request.setPaymentMethod(EPaymentMethod.CASH);
        request.setPaidAmount(0L);
        request.setClientRequestId(UUID.randomUUID());
        return request;
    }

    /** Kiểm tra đoạn code phải báo lỗi, đúng mã lỗi HTTP. */
    protected static void assertFails(HttpStatus status, ThrowingCallable action) {
        Assertions.assertThatThrownBy(action)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> Assertions.assertThat(e.getStatusCode()).isEqualTo(status));
    }

    /**
     * Cho nhiều người bấm CÙNG MỘT LÚC rồi đếm xem mấy người được.
     *
     * Cú pháp: CountDownLatch là vạch xuất phát. Mọi luồng chờ ở vạch, countDown() là cùng chạy.
     *
     * @return số lượt thành công, các lượt bị từ chối (ResponseStatusException) thì không tính
     */
    protected static int runTogether(int times, Callable<?> action) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(times)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < times; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    try {
                        action.call();
                        return true;
                    } catch (ResponseStatusException e) {
                        return false;
                    }
                }));
            }
            start.countDown();
            int succeeded = 0;
            for (Future<Boolean> result : results) {
                succeeded += result.get() ? 1 : 0;
            }
            return succeeded;
        }
    }
}
