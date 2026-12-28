package com.thesis.backend.shared.constant;

/**
 * MỌI CÂU BÁO LỖI của máy chủ nằm ở đây. Người dùng đọc được nguyên văn trên màn hình,
 * nên câu phải là tiếng Việt thường, nói rõ sai gì và làm gì tiếp, không có từ kỹ thuật.
 */
public final class ErrorMessage {
    // dùng chung
    public static final String QUANTITY_INVALID = "Số lượng phải lớn hơn 0, tối đa 1.000.000 và không quá 2 số lẻ.";
    public static final String MONEY_TOO_LARGE = "Số tiền quá lớn, vui lòng kiểm tra lại giá và số lượng.";
    public static final String TOO_MANY_LINES = "Mỗi lần tối đa 200 dòng.";
    public static final String PHONE_INVALID = "Số điện thoại chỉ gồm chữ số, khoảng trắng và các dấu + - . ( ).";
    public static final String EMPTY_ACTIVE = "Vui lòng chọn trạng thái.";
    public static final String EMPTY_CLIENT_REQUEST_ID = "Thiếu mã của lần lưu này, vui lòng tải lại trang.";
    public static final String INVALID_DATA = "Dữ liệu gửi lên không đúng định dạng.";
    public static final String INVALID_REQUEST = "Yêu cầu không hợp lệ.";
    public static final String REQUEST_TOO_LARGE = "Dữ liệu gửi lên quá lớn.";
    public static final String DATA_CONFLICT = "Dữ liệu vừa được người khác thay đổi, vui lòng tải lại rồi thử lại.";
    public static final String INTERNAL_ERROR = "Có lỗi xảy ra, dữ liệu chưa được lưu. Hãy báo quản trị viên mã lỗi ";

    // auth
    public static final String AUTH_EMPTY_PHONE = "Số điện thoại không được để trống.";
    public static final String AUTH_EMPTY_PASSWORD = "Mật khẩu không được để trống.";
    public static final String AUTH_ACCOUNT_NOT_FOUND = "Số điện thoại hoặc mật khẩu không đúng.";
    public static final String AUTH_DISABLE = "Tài khoản đã bị khóa.";
    public static final String AUTH_INVALID_PASSWORD_SIZE = "Mật khẩu phải có ít nhất 8 ký tự.";
    public static final String AUTH_REFRESH_TOKEN_INVALID = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
    public static final String AUTH_SHA256_NOT_AVAILABLE = "SHA-256 không khả dụng.";
    public static final String AUTH_UNAUTHORIZED = "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn.";
    public static final String AUTH_EMPTY_NEW_PASSWORD = "Mật khẩu mới không được để trống.";
    public static final String AUTH_CURRENT_PASSWORD_INVALID = "Mật khẩu hiện tại không đúng.";
    public static final String AUTH_NEW_PASSWORD_SAME = "Mật khẩu mới phải khác mật khẩu hiện tại.";
    public static final String AUTH_PASSWORD_TOO_LONG = "Mật khẩu quá dài, tối đa khoảng 70 ký tự.";
    public static final String AUTH_PASSWORD_WEAK = "Mật khẩu này dễ đoán. Hãy ghép vài từ dễ nhớ, ví dụ: gachmen trang nha.";
    public static final String AUTH_PASSWORD_HAS_PHONE = "Mật khẩu không được chứa số điện thoại của bạn.";
    public static final String AUTH_BLOCKED = "Gõ sai quá nhiều lần. Vui lòng thử lại sau ";
    public static final String AUTH_EMPTY_ACCOUNT = "Vui lòng chọn người.";
    public static final String AUTH_PIN_INVALID = "Mã PIN không đúng.";
    public static final String AUTH_PIN_INVALID_FORMAT = "Mã PIN gồm 4 đến 6 chữ số.";
    public static final String AUTH_PIN_WEAK = "Mã PIN này dễ đoán, đừng dùng số lặp như 1111 hoặc số liên tiếp như 1234.";
    public static final String AUTH_PIN_NOT_ALLOWED = "Quản trị viên không dùng mã PIN.";

    // account
    public static final String ACCOUNT_NOT_FOUND = "Không tìm thấy tài khoản.";
    public static final String ACCOUNT_EMPTY_NAME = "Tên hiển thị không được để trống.";
    public static final String ACCOUNT_INVALID_NAME_SIZE = "Tên hiển thị tối đa 100 ký tự.";
    public static final String ACCOUNT_INVALID_PHONE = "Số điện thoại đăng nhập phải bắt đầu bằng 0 và có 9 đến 11 chữ số.";
    public static final String ACCOUNT_EMPTY_PIN = "Người bán phải có mã PIN để đổi người trên máy chung.";
    public static final String ACCOUNT_FORBIDDEN = "Bạn không có quyền thực hiện thao tác này.";
    public static final String ACCOUNT_CANNOT_UPDATE_SELF = "Không thể tự khóa hoặc tự bỏ quyền quản trị của chính mình.";
    public static final String ACCOUNT_CANNOT_RESET_SELF_PASSWORD = "Hãy dùng chức năng đổi mật khẩu cho tài khoản của chính mình.";
    public static final String ACCOUNT_EMPTY_ACTIVE = "Trạng thái kích hoạt không được để trống.";
    public static final String ACCOUNT_EMPTY_ADMIN = "Quyền quản trị không được để trống.";
    public static final String ACCOUNT_PHONE_EXISTS = "Số điện thoại đã được sử dụng.";
    public static final String ACCOUNT_CANNOT_DELETE_SELF = "Không thể tự xóa tài khoản của chính mình.";
    public static final String ACCOUNT_IN_USE = "Tài khoản đã có đơn hàng hoặc lịch sử nên không xóa được. Hãy khóa tài khoản này.";
    public static final String ACCOUNT_ADMIN_IN_SHOP = "Tài khoản đang làm việc trong một cửa hàng nên không chuyển thành quản trị viên được.";
    public static final String ACCOUNT_LAST_ADMIN = "Phải còn ít nhất một quản trị viên đang hoạt động.";

    // shop
    public static final String SHOP_EMPTY_NAME = "Tên cửa hàng không được để trống.";
    public static final String SHOP_INVALID_NAME_SIZE = "Tên cửa hàng không được vượt quá 255 ký tự.";
    public static final String SHOP_EMPTY_ACCOUNT = "Tài khoản không được để trống.";
    public static final String SHOP_EMPTY_ACCOUNTS = "Danh sách tài khoản không được để trống.";
    public static final String SHOP_ACCOUNT_DUPLICATED = "Mỗi tài khoản chỉ được chọn một lần trong cửa hàng.";
    public static final String SHOP_NOT_FOUND = "Không tìm thấy cửa hàng.";
    public static final String SHOP_FORBIDDEN = "Bạn không có quyền làm việc này.";
    public static final String SHOP_EMPTY_ROLE = "Vai trò trong cửa hàng không được để trống.";
    public static final String SHOP_ACCOUNT_EXISTS = "Tài khoản đã thuộc cửa hàng này.";
    public static final String SHOP_ROLE_INVALID = "Mỗi người phải có đúng một vai trò: Chủ cửa hàng hoặc Nhân viên.";
    public static final String SHOP_ADMIN_NOT_ALLOWED = "Quản trị viên không vào cửa hàng được, để giữ kín doanh thu. Hãy tạo một tài khoản khác.";
    public static final String SHOP_HAS_DATA = "Cửa hàng đã có sản phẩm hoặc đơn hàng nên không xóa được.";
    public static final String SHOP_INVALID_DESCRIPTION = "Dòng ngành hàng tối đa 500 ký tự.";
    public static final String SHOP_INVALID_ADDRESS = "Địa chỉ tối đa 255 ký tự.";
    public static final String SHOP_INVALID_PHONE = "Số điện thoại cửa hàng tối đa 100 ký tự.";
    public static final String SHOP_INVALID_TAX_CODE = "Mã số thuế gồm 10 đến 14 chữ số, có thể có dấu gạch ngang.";

    // product
    public static final String NAME_EMPTY = "Tên không được để trống.";
    public static final String NAME_INVALID_SIZE = "Tên không được vượt quá 255 ký tự.";
    public static final String PRODUCT_NOT_FOUND = "Không tìm thấy sản phẩm.";
    public static final String PRODUCT_EMPTY_IDS = "Vui lòng chọn ít nhất một sản phẩm.";
    public static final String PRODUCT_INACTIVE = "Sản phẩm đã ngừng kinh doanh: ";
    public static final String PRODUCT_PARENT_INACTIVE = "Sản phẩm gốc đang ngừng kinh doanh, hãy mở lại sản phẩm gốc trước.";
    public static final String PRODUCT_PRICE_CHANGED = "Giá của sản phẩm vừa được người khác đổi. Vui lòng xem giá mới rồi lưu lại.";
    public static final String PRODUCT_INVALID_UNIT_SIZE = "Đơn vị tính tối đa 50 ký tự.";
    public static final String PRODUCT_INVALID_DESCRIPTION_SIZE = "Mô tả không được vượt quá 2.000 ký tự.";
    public static final String PRODUCT_INVALID_CODE_SIZE = "Mã sản phẩm không được vượt quá 64 ký tự.";
    public static final String PRODUCT_CODE_EXISTS = "Mã sản phẩm đã tồn tại.";
    public static final String PRODUCT_INVALID_PRICE = "Giá phải là số nguyên từ 0 đến 10.000.000.000 đồng.";
    public static final String PRODUCT_INVALID_IMAGE = "Đường dẫn ảnh không hợp lệ.";
    public static final String PRODUCT_INVALID_PARENT = "Sản phẩm cha phải là sản phẩm gốc.";
    public static final String PRODUCT_NOT_ROOT = "Chỉ thực hiện được trên sản phẩm gốc.";
    public static final String PRODUCT_CATEGORY_NOT_FOUND = "Không tìm thấy danh mục.";
    public static final String PRODUCT_CATEGORY_IN_USE = "Danh mục còn sản phẩm (kể cả sản phẩm đã ngừng kinh doanh), không xóa được.";
    public static final String PRODUCT_CATEGORY_NAME_EXISTS = "Tên danh mục đã có.";
    public static final String PRODUCT_ATTRIBUTE_NOT_FOUND = "Không tìm thấy thuộc tính.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_NOT_FOUND = "Không tìm thấy giá trị thuộc tính.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_EMPTY = "Giá trị thuộc tính không được để trống.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_INVALID_SIZE = "Giá trị thuộc tính không được vượt quá 255 ký tự.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_INVALID = "Giá trị thuộc tính không hợp lệ với sản phẩm.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_DUPLICATED = "Mỗi thuộc tính chỉ được chọn một giá trị.";

    // product create
    public static final String PRODUCT_VARIANT_INVALID = "Biến thể không hợp lệ.";
    public static final String PRODUCT_TOO_MANY_VARIANTS = "Chỉ được tạo tối đa 100 biến thể mỗi lần.";
    public static final String PRODUCT_VARIANT_NESTED = "Biến thể không được kèm thuộc tính hoặc biến thể riêng.";
    public static final String PRODUCT_CODE_DUPLICATED = "Mã sản phẩm bị trùng trong yêu cầu.";
    public static final String PRODUCT_ATTRIBUTE_DUPLICATED = "Tên thuộc tính hoặc giá trị thuộc tính bị trùng.";
    public static final String PRODUCT_ATTRIBUTE_SELECTION_INVALID = "Thuộc tính hoặc giá trị được chọn không tồn tại.";

    // stock
    public static final String STOCK_EMPTY_PRODUCT = "Sản phẩm không được để trống.";
    public static final String STOCK_INVALID_MIN = "Ngưỡng sắp hết phải từ 0 đến 1.000.000 và không quá 2 số lẻ.";
    public static final String STOCK_INVALID_ACTUAL = "Số đếm được phải từ 0 đến 1.000.000 và không quá 2 số lẻ.";
    public static final String STOCK_CHANGED = "Tồn kho vừa thay đổi vì có người bán hoặc nhập hàng. Vui lòng xem số mới rồi đếm lại.";
    public static final String STOCK_NO_CHANGE = "Số đếm được bằng đúng tồn kho, không có gì để lưu.";
    public static final String STOCK_INVALID_COST_PRICE = "Giá nhập phải là số nguyên từ 0 đến 10.000.000.000 đồng.";
    public static final String STOCK_RECEIPT_NOT_FOUND = "Không tìm thấy phiếu nhập.";
    public static final String STOCK_RECEIPT_EMPTY_PRODUCTS = "Phiếu nhập phải có ít nhất một món.";
    public static final String STOCK_RECEIPT_PRODUCT_DUPLICATED = "Mỗi món chỉ được ghi một dòng trong phiếu nhập.";
    public static final String STOCK_RECEIPT_ALREADY_SAVED = "Phiếu này đã lưu trước đó với nội dung khác. Mã phiếu đã lưu: ";
    public static final String STOCK_INVALID_INITIAL = "Tồn ban đầu phải từ 0 đến 1.000.000 và không quá 2 số lẻ.";
    public static final String STOCK_INVALID_NOTE_SIZE = "Ghi chú không được vượt quá 255 ký tự.";
    public static final String STOCK_EMPTY_STATUS = "Trạng thái tồn kho không được để trống.";
    public static final String STOCK_DISABLED = "Sản phẩm này không theo dõi tồn kho: ";

    // supplier
    public static final String SUPPLIER_NOT_FOUND = "Không tìm thấy nhà phân phối.";
    public static final String SUPPLIER_NAME_EXISTS = "Đang có nhà phân phối khác trùng tên này.";
    public static final String SUPPLIER_INACTIVE = "Nhà phân phối đã ngừng hợp tác, vui lòng chọn nhà khác.";
    public static final String SUPPLIER_INVALID_ADDRESS = "Địa chỉ tối đa 255 ký tự.";

    // sale order
    public static final String SALE_ORDER_NOT_FOUND = "Không tìm thấy đơn hàng.";
    public static final String SALE_ORDER_EMPTY_PRODUCTS = "Đơn hàng phải có ít nhất một sản phẩm.";
    public static final String SALE_ORDER_EMPTY_PRODUCT = "Sản phẩm trong đơn không được để trống.";
    public static final String SALE_ORDER_PRODUCT_DUPLICATED = "Mỗi sản phẩm chỉ được xuất hiện một lần trong đơn.";
    public static final String SALE_ORDER_INVALID_DISCOUNT = "Giảm giá phải từ 0 đến đúng bằng tổng tiền hàng.";
    public static final String SALE_ORDER_INVALID_UNIT_PRICE = "Đơn giá phải là số nguyên từ 0 đến 10.000.000.000 đồng.";
    public static final String SALE_ORDER_EMPTY_PAYMENT_METHOD = "Vui lòng chọn tiền mặt hoặc chuyển khoản.";
    public static final String SALE_ORDER_EMPTY_PAID_AMOUNT = "Vui lòng nhập số tiền khách trả. Khách chưa trả thì nhập 0.";
    public static final String SALE_ORDER_INVALID_PAID_AMOUNT = "Số tiền khách trả phải từ 0 đến đúng bằng tổng đơn.";
    public static final String SALE_ORDER_INVALID_CUSTOMER_NAME = "Tên khách tối đa 100 ký tự.";
    public static final String SALE_ORDER_INVALID_REASON_SIZE = "Lý do tối đa 200 ký tự.";
    public static final String SALE_ORDER_NOT_ENOUGH_STOCK = "Có món không đủ hàng trong kho.";
    public static final String SALE_ORDER_ALREADY_SAVED = "Đơn này đã lưu trước đó với nội dung khác. Mã đơn đã lưu: ";
    public static final String SALE_ORDER_PAID_CHANGED = "Số tiền đã trả vừa được người khác cập nhật. Vui lòng xem số mới rồi thu lại.";
    public static final String SALE_ORDER_PAID_NOT_CHANGED = "Số tiền đã trả không thay đổi.";
    public static final String SALE_ORDER_PAID_DECREASE_FORBIDDEN = "Chỉ chủ cửa hàng được sửa giảm số tiền khách đã trả.";
    public static final String SALE_ORDER_PAID_DECREASE_REASON = "Sửa giảm số tiền khách đã trả thì phải ghi lý do.";
    public static final String SALE_ORDER_INVALID_NOTE_SIZE = "Ghi chú không được vượt quá 255 ký tự.";
    public static final String SALE_ORDER_CANCELLED = "Đơn hàng đã hủy trước đó.";

    // statistic
    public static final String STATISTIC_EMPTY_DATE = "Khoảng thời gian thống kê không được để trống.";
    public static final String STATISTIC_INVALID_DATE = "Năm của khoảng thời gian thống kê phải từ 1 đến 9999.";
    public static final String STATISTIC_INVALID_DAYS = "Số ngày phải từ 1 đến 3.650.";

    // code
    public static final String CODE_INVALID_COUNT = "Số lượng mã phải lớn hơn hoặc bằng 1.";
    public static final String CODE_NOT_ENOUGH = "Không còn đủ mã để cấp.";

    // excel
    public static final String EXCEL_EMPTY_FILE = "Vui lòng chọn file Excel.";
    public static final String EXCEL_INVALID_SIZE = "File Excel không được vượt quá 5MB.";
    public static final String EXCEL_INVALID_FILE = "Không đọc được file, vui lòng dùng file Excel định dạng .xlsx.";
    public static final String EXCEL_INVALID_HEADER = "File thiếu cột bắt buộc, vui lòng dùng đúng file mẫu.";
    public static final String EXCEL_EMPTY_ROWS = "File không có dòng dữ liệu nào.";
    public static final String EXCEL_TOO_MANY_ROWS = "Mỗi lần chỉ được nhập tối đa 1.000 dòng.";
    public static final String EXCEL_INVALID_ROW = "Dòng dữ liệu không hợp lệ.";
    public static final String EXCEL_WRITE_ERROR = "Không thể tạo file Excel, vui lòng thử lại sau.";
    public static final String EXCEL_REQUIRED = "Không được để trống.";
    public static final String EXCEL_INVALID_TEXT_SIZE = "Không được vượt quá 255 ký tự.";
    public static final String EXCEL_INVALID_NUMBER = "Phải là số nguyên, tối đa 11 chữ số, không có dấu phân cách.";
    public static final String EXCEL_INVALID_DECIMAL = "Phải là số lớn hơn hoặc bằng 0, không quá 2 số lẻ, ví dụ 2.5.";
    public static final String EXCEL_INVALID_BOOLEAN = "Chỉ được nhập Có hoặc Không.";
    public static final String EXCEL_STOCK_DISABLED = "Cột Theo dõi tồn đang là Không thì không được có tồn ban đầu.";
    public static final String EXCEL_ALREADY_IMPORTED = "Danh sách này đã được lưu rồi, vui lòng xem lại trang Sản phẩm.";
    public static final String EXCEL_DUPLICATED_CODE = "Mã sản phẩm bị trùng trong file.";

    // ai
    public static final String AI_NOT_CONFIGURED = "Chưa cấu hình API key của Gemini.";
    public static final String AI_INVALID_IMAGE_COUNT = "Vui lòng chọn từ 1 đến 5 ảnh.";
    public static final String AI_INVALID_IMAGE_SIZE = "Tổng dung lượng ảnh không được vượt quá 14MB.";
    public static final String AI_QUOTA_EXCEEDED = "Đã hết lượt dùng AI, vui lòng thử lại sau.";
    public static final String AI_ERROR = "Không gọi được AI, vui lòng kiểm tra API key hoặc thử lại sau.";
    public static final String AI_BUSY = "AI đang quá tải hoặc phản hồi quá lâu, vui lòng thử lại sau.";
    public static final String AI_INVALID_RESPONSE = "AI không đọc được ảnh này, vui lòng thử ảnh khác.";
    public static final String AI_TOO_LONG = "Ảnh có quá nhiều sản phẩm, vui lòng chia thành nhiều lần.";
    public static final String AI_EMPTY_PRODUCTS = "Không tìm thấy sản phẩm nào trong ảnh.";

    // error log
    public static final String ERROR_LOG_NOT_FOUND = "Không tìm thấy lỗi này.";

    // cache
    public static final String CACHE_ERROR = "Không thể kết nối bộ nhớ đệm, vui lòng thử lại sau.";

    // storage
    public static final String IMAGE_EMPTY = "Ảnh không được để trống.";
    public static final String IMAGE_INVALID_SIZE = "Ảnh không được vượt quá 5MB.";
    public static final String IMAGE_INVALID_TYPE = "Ảnh phải có định dạng JPG, PNG hoặc WEBP.";
    public static final String STORAGE_ERROR = "Không thể xử lý tệp, vui lòng thử lại sau.";

    // filter
    public static final String FILTER_TOO_MANY = "Quá nhiều điều kiện lọc.";
    public static final String FILTER_KEYWORD_TOO_LONG = "Từ khóa tìm kiếm tối đa 200 ký tự.";
    public static final String FILTER_EMPTY_NAME = "Tên trường lọc không được để trống.";
    public static final String FILTER_EMPTY_TYPE = "Kiểu lọc không được để trống.";
    public static final String FILTER_INVALID_FIELD = "Trường lọc không hợp lệ.";
    public static final String FILTER_INVALID_TYPE = "Kiểu lọc không phù hợp với trường dữ liệu.";
    public static final String FILTER_INVALID_VALUE = "Giá trị lọc không hợp lệ.";
    public static final String FILTER_INVALID_DATE_RANGE = "Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu.";
    public static final String FILTER_INVALID_SORT = "Trường sắp xếp không hợp lệ.";
    public static final String FILTER_INVALID_CONFIG = "Cấu hình bộ lọc không hợp lệ.";
    public static final String PAGING_INVALID_PAGE_INDEX = "Trang phải lớn hơn hoặc bằng 1.";
    public static final String PAGING_INVALID_PAGE_SIZE = "Số dòng mỗi trang phải từ 1 đến 100.";

    private ErrorMessage() {
    }
}
