package com.thesis.backend.middleware;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.jayway.jsonpath.JsonPath;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.support.DatabaseTest;

/**
 * AI ĐƯỢC GỌI ĐỊA CHỈ NÀO: gọi hết mọi địa chỉ của API, mỗi địa chỉ bằng năm loại người.
 *
 * Quyền được kiểm tra ở dòng đầu của từng hàm trong service, quên một hàm là hở một chỗ mà nhìn giao diện không thấy.
 * Thêm địa chỉ mới thì phải thêm một dòng vào bảng TABLE, không thêm thì test thứ nhất báo hỏng.
 */
@AutoConfigureMockMvc
class ApiPermissionTest extends DatabaseTest {
    /** PUBLIC: chưa đăng nhập cũng gọi được. ANYONE: ai đã đăng nhập. WORKER: chủ và nhân viên của đúng quán đó. */
    private enum Who {
        PUBLIC, ANYONE, WORKER, OWNER, ADMIN
    }

    private record Api(Who who, String method, String path, String body) {
        /** Bỏ phần sau dấu ? và tên trong ngoặc nhọn, để so được với địa chỉ khai báo trong controller. */
        String pattern() {
            return method + " " + path.replaceAll("\\?.*", "").replaceAll("\\{\\w+}", "{}");
        }
    }

    private record Caller(String name, Who who, boolean isSameShop, String token, String accountId) {
        boolean isAllowed(Who required) {
            return switch (required) {
                case PUBLIC -> true;
                case ANYONE -> token != null;
                case WORKER -> isSameShop && (who == Who.OWNER || who == Who.WORKER);
                case OWNER -> isSameShop && who == Who.OWNER;
                case ADMIN -> who == Who.ADMIN;
            };
        }
    }

    /**
     * Mỗi dòng: ai được gọi, phương thức, địa chỉ, dữ liệu gửi kèm.
     *
     * {id} được thay bằng một mã ngẫu nhiên không có thật, nên người được phép sẽ nhận "không tìm thấy" chứ không làm hỏng
     * gì. {shop} là quán đang thử, {me} là mã của chính người gọi. FILE là gửi kèm một file.
     */
    private static final String TABLE = """
            PUBLIC POST /auth/login {"phone":"0999999999","password":"khong co that"}
            PUBLIC POST /auth/refresh
            PUBLIC POST /auth/logout
            ANYONE GET /auth/switchable
            ANYONE POST /auth/switch {"account_id":"{id}","pin":"2580"}
            ANYONE POST /auth/change-password {"current_password":"sai mat khau","new_password":"mat khau moi 99"}
            ANYONE POST /auth/change-pin {"current_password":"sai mat khau","new_pin":"2580"}
            ANYONE GET /account/{me}
            ANYONE POST /shop/search {"page_index":1,"page_size":5}
            ADMIN POST /admin/account/search {"page_index":1,"page_size":5}
            ADMIN POST /admin/account {"name":"x","phone":"0900000000","password":"gach men trang nha","pin":"2580","is_admin":false,"is_active":true}
            ADMIN PATCH /admin/account/{id} {"name":"x","phone":"0900000000","password":null,"pin":null}
            ADMIN PATCH /admin/account/{id}/active {"is_active":false}
            ADMIN DELETE /admin/account/{id}
            ADMIN POST /admin/shop/search {"page_index":1,"page_size":5}
            ADMIN POST /admin/shop {"name":"x","accounts":[{"account_id":"{id}","role_code":"11"}]}
            ADMIN PATCH /admin/shop/{id} {"name":"x","accounts":[]}
            ADMIN DELETE /admin/shop/{id}
            ADMIN GET /admin/shop/{shop}/account
            ADMIN POST /admin/history/search {"page_index":1,"page_size":5}
            ADMIN POST /admin/error-log/search {"page_index":1,"page_size":5}
            ADMIN PATCH /admin/error-log/{id}/resolved {"is_resolved":true}
            OWNER PATCH /shop/{shop} {"name":"Quán thử"}
            OWNER POST /shop/{shop}/history/search {"page_index":1,"page_size":5}
            WORKER POST /product/search?shop_id={shop} {"page_index":1,"page_size":5}
            OWNER GET /product/{id}?shop_id={shop}
            OWNER POST /product?shop_id={shop} {"name":"Thử quyền","sale_price":1000,"cost_price":500,"has_stock":true,"unit_name":"cái","product_category_id":"{id}"}
            OWNER PUT /product/{id}?shop_id={shop} {"name":"x","sale_price":1,"cost_price":1,"expected_sale_price":1,"expected_cost_price":1,"unit_name":"cái","min_stock":0}
            OWNER PATCH /product/{id}/stock-status?shop_id={shop} {"has_stock":true}
            OWNER PATCH /product/active?shop_id={shop} {"ids":["{id}"],"is_active":false}
            OWNER POST /product/image?shop_id={shop} FILE
            WORKER GET /product/category?shop_id={shop}
            OWNER POST /product/category?shop_id={shop} {"name":"Gạch ốp lát"}
            OWNER PUT /product/category/{id}?shop_id={shop} {"name":"x"}
            OWNER DELETE /product/category/{id}?shop_id={shop}
            OWNER POST /product/{id}/attribute?shop_id={shop} {"name":"x","values":["a"]}
            OWNER PUT /product/{id}/attribute/{id}?shop_id={shop} {"name":"x"}
            OWNER DELETE /product/{id}/attribute/{id}?shop_id={shop}
            OWNER POST /product/{id}/attribute/{id}/value?shop_id={shop} {"value":"x"}
            OWNER PUT /product/{id}/attribute/{id}/value/{id}?shop_id={shop} {"value":"x"}
            OWNER DELETE /product/{id}/attribute/{id}/value/{id}?shop_id={shop}
            WORKER POST /sale-order/search?shop_id={shop} {"page_index":1,"page_size":5}
            WORKER GET /sale-order/{id}?shop_id={shop}
            WORKER POST /sale-order?shop_id={shop} {"products":[{"product_id":"{id}","product_quantity":1,"product_unit_price":1}],"discount":0,"payment_method":"CASH","paid_amount":0,"client_request_id":"{id}"}
            WORKER PATCH /sale-order/{id}/payment?shop_id={shop} {"paid_amount":1,"expected_paid_amount":0}
            OWNER POST /sale-order/{id}/cancel?shop_id={shop} {"reason":"x"}
            WORKER POST /stock/search?shop_id={shop} {"page_index":1,"page_size":5}
            WORKER POST /stock/history/search?shop_id={shop} {"page_index":1,"page_size":5}
            OWNER POST /stock/adjust?shop_id={shop} {"product_id":"{id}","actual_stock":1,"expected_stock":0}
            WORKER POST /stock/receipt/search?shop_id={shop} {"page_index":1,"page_size":5}
            WORKER POST /stock/receipt?shop_id={shop} {"products":[{"product_id":"{id}","quantity":1,"cost_price":1}],"client_request_id":"{id}","update_cost_price":true}
            WORKER GET /supplier?shop_id={shop}
            OWNER POST /supplier?shop_id={shop} {"name":"Điện máy X"}
            OWNER PUT /supplier/{id}?shop_id={shop} {"name":"x"}
            OWNER PATCH /supplier/{id}/active?shop_id={shop} {"is_active":false}
            OWNER GET /statistic/revenue?shop_id={shop}&from_date=2026-12-01&to_date=2026-12-27
            OWNER POST /statistic/product/search?shop_id={shop} {"page_index":1,"page_size":5,"from_date":"2026-12-01","to_date":"2026-12-27"}
            OWNER GET /statistic/category?shop_id={shop}&from_date=2026-12-01&to_date=2026-12-27
            OWNER POST /statistic/stock-alert/search?shop_id={shop} {"page_index":1,"page_size":5}
            OWNER GET /statistic/slow-product?shop_id={shop}
            OWNER GET /statistic/account?shop_id={shop}&from_date=2026-12-01&to_date=2026-12-27
            OWNER GET /statistic/time?shop_id={shop}&from_date=2026-12-01&to_date=2026-12-27
            OWNER GET /statistic/export?shop_id={shop}&from_date=2026-12-01&to_date=2026-12-27
            OWNER GET /statistic/revenue-book?shop_id={shop}&from_date=2026-12-01&to_date=2026-12-27
            OWNER GET /excel/template?shop_id={shop}&type=PRODUCT
            OWNER POST /excel/read?shop_id={shop}&type=PRODUCT FILE
            OWNER POST /excel/read-image?shop_id={shop} FILE
            OWNER POST /excel/check?shop_id={shop}&type=PRODUCT {"rows":[{"row_number":2,"values":{"name":"x"}}]}
            OWNER POST /excel/import?shop_id={shop} {"rows":[{"row_number":2,"values":{"name":""}}],"client_request_id":"{id}"}
            """;

    private static final List<Api> APIS = TABLE.lines().map(line -> {
        // Cắt tối đa 4 phần, vì dữ liệu gửi kèm cũng có dấu cách
        String[] parts = line.split(" ", 4);
        return new Api(Who.valueOf(parts[0]), parts[1], parts[2], parts.length > 3 ? parts[3] : null);
    }).toList();

    @Autowired
    private MockMvc _mockMvc;

    /** Danh sách mọi địa chỉ mà Spring đang nhận. Qualifier để chọn đúng cái của mình, Spring còn vài cái khác cùng loại. */
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping _handlerMapping;

    private String login(String phone, String password) throws Exception {
        String response = _mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"%s\",\"password\":\"%s\"}".formatted(phone, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.access_token");
    }

    private MockHttpServletResponse call(Api api, Caller caller, TestShop shop) throws Exception {
        String path = fill(api.path(), caller, shop);
        AbstractMockHttpServletRequestBuilder<?> builder;
        if ("FILE".equals(api.body())) {
            // API đọc ảnh nhận nhiều file nên ô tên là "files", các API khác là "file"
            builder = multipart(path).file(path.contains("read-image") ? "files" : "file",
                    "khong phai anh".getBytes(StandardCharsets.UTF_8));
        } else {
            builder = request(HttpMethod.valueOf(api.method()), path);
            if (api.body() != null) {
                builder.contentType(MediaType.APPLICATION_JSON).content(fill(api.body(), caller, shop));
            }
        }
        // Gọi đăng xuất kèm vé thì vé bị thu, các địa chỉ sau gọi sẽ thành chưa đăng nhập
        if (caller.token() != null && !path.equals("/auth/logout")) {
            builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + caller.token());
        }
        return _mockMvc.perform(builder).andReturn().getResponse();
    }

    private static String fill(String text, Caller caller, TestShop shop) {
        String filled = text.replace("{shop}", shop.id().toString()).replace("{me}", caller.accountId());
        while (filled.contains("{id}")) {
            filled = filled.replaceFirst("\\{id}", UUID.randomUUID().toString());
        }
        return filled;
    }

    /**
     * Có bị chặn vì quyền không. Chưa đăng nhập thì bộ lọc trả 401 không kèm chữ nào; không đủ quyền thì service trả 403 kèm
     * một trong hai câu dưới. Các lỗi 401, 403 khác (sai mật khẩu, sai PIN) nghĩa là đã được vào bên trong.
     */
    private static boolean isBlocked(MockHttpServletResponse response) {
        String body = new String(response.getContentAsByteArray(), StandardCharsets.UTF_8);
        return switch (response.getStatus()) {
            case 401 -> body.isEmpty();
            case 403 -> body.contains(ErrorMessage.SHOP_FORBIDDEN) || body.contains(ErrorMessage.ACCOUNT_FORBIDDEN);
            default -> false;
        };
    }

    @Test
    @DisplayName("Bảng quyền có đủ mọi địa chỉ khai báo trong các controller")
    void coversEveryAddress() {
        List<String> declared = _handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getValue().getBeanType().getPackageName().equals("com.thesis.backend.controller"))
                .flatMap(entry -> entry.getKey().getPatternValues().stream()
                        .map(path -> entry.getKey().getMethodsCondition().getMethods().iterator().next() + " "
                                + path.replaceAll("\\{\\w+}", "{}")))
                .toList();

        assertThat(APIS.stream().map(Api::pattern)).containsExactlyInAnyOrderElementsOf(declared);
    }

    @Test
    @DisplayName("Mỗi địa chỉ gọi bằng 5 loại người: đúng người thì vào được, sai người thì bị chặn")
    void letsOnlyTheRightPeopleIn() throws Exception {
        TestShop shop = createShop();
        TestShop other = createShop();
        List<Caller> callers = List.of(
                new Caller("chưa đăng nhập", null, false, null, UUID.randomUUID().toString()),
                new Caller("nhân viên", Who.WORKER, true, login(shop.staff().getPhone(), STAFF_PASSWORD),
                        shop.staff().getId()),
                new Caller("chủ", Who.OWNER, true, login(shop.owner().getPhone(), OWNER_PASSWORD),
                        shop.owner().getId()),
                new Caller("chủ quán khác", Who.OWNER, false, login(other.owner().getPhone(), OWNER_PASSWORD),
                        other.owner().getId()),
                new Caller("quản trị viên", Who.ADMIN, false, login("0900000000", "quan tri vien test"),
                        admin().getId()));

        // Gom hết chỗ sai rồi báo một lần, thay vì dừng ở chỗ sai đầu tiên
        List<String> wrong = new ArrayList<>();
        for (Api api : APIS) {
            for (Caller caller : callers) {
                MockHttpServletResponse response = call(api, caller, shop);
                boolean isAllowed = caller.isAllowed(api.who());
                if (isAllowed == isBlocked(response) || response.getStatus() >= 500) {
                    wrong.add("%s gọi %s %s: %d, đáng lẽ phải %s".formatted(caller.name(), api.method(), api.path(),
                            response.getStatus(), isAllowed ? "được vào" : "bị chặn"));
                }
            }
        }

        assertThat(wrong).isEmpty();
    }
}
