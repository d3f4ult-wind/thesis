package com.thesis.backend.shared.constant;

public final class ErrorMessage {
    // auth
    public static final String AUTH_EMPTY_PHONE = "Số điện thoại không được để trống.";
    public static final String AUTH_EMPTY_PASSWORD = "Mật khẩu không được để trống.";
    public static final String AUTH_ACCOUNT_NOT_FOUND = "Số điện thoại hoặc mật khẩu không đúng.";
    public static final String AUTH_DISABLE = "Tài khoản đã bị khóa.";
    public static final String AUTH_INVALID_PASSWORD_SIZE = "Mật khẩu phải có ít nhất 6 ký tự.";
    public static final String AUTH_REFRESH_TOKEN_INVALID = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
    public static final String AUTH_SHA256_NOT_AVAILABLE = "SHA-256 không khả dụng.";
    public static final String AUTH_UNAUTHORIZED = "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn.";
    public static final String AUTH_EMPTY_NEW_PASSWORD = "Mật khẩu mới không được để trống.";
    public static final String AUTH_CURRENT_PASSWORD_INVALID = "Mật khẩu hiện tại không đúng.";
    public static final String AUTH_NEW_PASSWORD_SAME = "Mật khẩu mới phải khác mật khẩu hiện tại.";

    // account
    public static final String ACCOUNT_NOT_FOUND = "Không tìm thấy tài khoản.";
    public static final String ACCOUNT_EMPTY_NAME = "Tên tài khoản không được để trống.";
    public static final String ACCOUNT_INVALID_NAME_SIZE = "Tên tài khoản không được vượt quá 255 ký tự.";
    public static final String ACCOUNT_FORBIDDEN = "Bạn không có quyền thực hiện thao tác này.";
    public static final String ACCOUNT_CANNOT_UPDATE_SELF = "Không thể tự thay đổi thông tin tài khoản của chính mình.";
    public static final String ACCOUNT_CANNOT_RESET_SELF_PASSWORD = "Hãy dùng chức năng đổi mật khẩu cho tài khoản của chính mình.";
    public static final String ACCOUNT_EMPTY_ACTIVE = "Trạng thái kích hoạt không được để trống.";
    public static final String ACCOUNT_EMPTY_ADMIN = "Quyền quản trị không được để trống.";
    public static final String ACCOUNT_PHONE_EXISTS = "Số điện thoại đã được sử dụng.";
    public static final String ACCOUNT_CANNOT_DELETE_SELF = "Không thể tự xóa tài khoản của chính mình.";
    public static final String ACCOUNT_IN_USE = "Tài khoản đang được sử dụng bởi dữ liệu khác, không thể xóa.";

    // shop
    public static final String SHOP_EMPTY_NAME = "Tên shop không được để trống.";
    public static final String SHOP_INVALID_NAME_SIZE = "Tên shop không được vượt quá 255 ký tự.";
    public static final String SHOP_INVALID_ADDRESS_SIZE = "Địa chỉ shop không được vượt quá 500 ký tự.";
    public static final String SHOP_EMPTY_ACCOUNT = "Tài khoản không được để trống.";
    public static final String SHOP_EMPTY_ACCOUNTS = "Danh sách tài khoản không được để trống.";
    public static final String SHOP_ACCOUNT_DUPLICATED = "Mỗi tài khoản chỉ được chọn một lần trong shop.";
    public static final String SHOP_NOT_FOUND = "Không tìm thấy shop.";
    public static final String SHOP_FORBIDDEN = "Bạn không có quyền thao tác với shop này.";
    public static final String SHOP_EMPTY_ROLE = "Role trong shop không được để trống.";
    public static final String SHOP_ACCOUNT_EXISTS = "Tài khoản đã thuộc shop này.";
    public static final String SHOP_ROLE_INVALID = "Role trong shop không hợp lệ.";

    // product
    public static final String NAME_EMPTY = "Tên không được để trống.";
    public static final String NAME_INVALID_SIZE = "Tên không được vượt quá 255 ký tự.";
    public static final String HISTORY_NOT_FOUND = "Không tìm thấy lịch sử thao tác.";
    public static final String HISTORY_DELETE_EMPTY = "Vui lòng chọn ít nhất một dòng lịch sử để xóa.";
    public static final String PRODUCT_NOT_FOUND = "Không tìm thấy sản phẩm.";
    public static final String PRODUCT_INVALID_CODE_SIZE = "Mã sản phẩm không được vượt quá 64 ký tự.";
    public static final String PRODUCT_CODE_EXISTS = "Mã sản phẩm đã tồn tại.";
    public static final String PRODUCT_INVALID_PRICE = "Giá phải lớn hơn hoặc bằng 0.";
    public static final String PRODUCT_INVALID_IMAGE = "Đường dẫn ảnh không hợp lệ.";
    public static final String PRODUCT_INVALID_PARENT = "Sản phẩm cha phải là sản phẩm gốc.";
    public static final String PRODUCT_NOT_ROOT = "Chỉ thực hiện được trên sản phẩm gốc.";
    public static final String PRODUCT_DELETE_EMPTY = "Vui lòng chọn ít nhất một sản phẩm để xóa.";
    public static final String PRODUCT_DELETE_MISSING_VARIANTS = "Phải chọn hết biến thể khi xóa sản phẩm gốc.";
    public static final String PRODUCT_HAS_VARIANTS = "Sản phẩm còn biến thể, không thể xóa.";
    public static final String PRODUCT_CATEGORY_NOT_FOUND = "Không tìm thấy danh mục.";
    public static final String PRODUCT_CATEGORY_IN_USE = "Danh mục đang được sử dụng, không thể xóa.";
    public static final String PRODUCT_ATTRIBUTE_NOT_FOUND = "Không tìm thấy thuộc tính.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_NOT_FOUND = "Không tìm thấy giá trị thuộc tính.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_EMPTY = "Giá trị thuộc tính không được để trống.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_INVALID_SIZE = "Giá trị thuộc tính không được vượt quá 255 ký tự.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_INVALID = "Giá trị thuộc tính không hợp lệ với sản phẩm.";
    public static final String PRODUCT_ATTRIBUTE_VALUE_DUPLICATED = "Mỗi thuộc tính chỉ được chọn một giá trị.";
    public static final String PRODUCT_UNIT_NOT_FOUND = "Không tìm thấy đơn vị.";
    public static final String PRODUCT_UNIT_INVALID = "Đơn vị không hợp lệ với sản phẩm.";
    public static final String PRODUCT_UNIT_INVALID_PARENT = "Đơn vị cha phải là đơn vị gốc của sản phẩm.";
    public static final String PRODUCT_UNIT_ROOT_EXISTS = "Sản phẩm đã có đơn vị gốc, đơn vị mới phải có đơn vị cha.";
    public static final String PRODUCT_UNIT_INVALID_RATE = "Tỷ lệ quy đổi phải là số nguyên lớn hơn 0.";
    public static final String PRODUCT_UNIT_ROOT_RATE = "Đơn vị gốc không có tỷ lệ quy đổi.";

    // product create
    public static final String PRODUCT_VARIANT_INVALID = "Biến thể không hợp lệ.";
    public static final String PRODUCT_TOO_MANY_VARIANTS = "Chỉ được tạo tối đa 100 biến thể mỗi lần.";
    public static final String PRODUCT_VARIANT_NESTED = "Biến thể không được kèm thuộc tính, đơn vị hoặc biến thể riêng.";
    public static final String PRODUCT_CODE_DUPLICATED = "Mã sản phẩm bị trùng trong yêu cầu.";
    public static final String PRODUCT_ATTRIBUTE_DUPLICATED = "Tên thuộc tính hoặc giá trị thuộc tính bị trùng.";
    public static final String PRODUCT_ATTRIBUTE_SELECTION_INVALID = "Thuộc tính hoặc giá trị được chọn không tồn tại.";
    public static final String PRODUCT_UNIT_DUPLICATED = "Tên đơn vị bị trùng.";

    // stock
    public static final String STOCK_NOT_FOUND = "Không tìm thấy phiếu kho.";
    public static final String STOCK_BELONGS_TO_SALE_ORDER = "Không thể xóa phiếu kho thuộc đơn hàng, vui lòng sửa, hủy hoặc xóa đơn hàng.";
    public static final String STOCK_DELETE_EMPTY = "Vui lòng chọn ít nhất một phiếu kho để xóa.";
    public static final String STOCK_EMPTY_PRODUCT = "Sản phẩm không được để trống.";
    public static final String STOCK_INVALID_AMOUNT = "Số lượng phải là số nguyên từ 1 đến 1.000.000.000.";
    public static final String STOCK_INVALID_INITIAL = "Tồn ban đầu phải từ -1.000.000.000 đến 1.000.000.000.";
    public static final String STOCK_INVALID_NOTE_SIZE = "Ghi chú không được vượt quá 255 ký tự.";
    public static final String STOCK_EMPTY_STATUS = "Trạng thái tồn kho không được để trống.";
    public static final String STOCK_DISABLED = "Sản phẩm chưa bật tồn kho.";
    public static final String STOCK_INVALID_LIMIT = "Tồn tối thiểu không được lớn hơn tồn tối đa.";
    public static final String STOCK_BELOW_MIN = "Tồn kho sau thao tác thấp hơn mức tồn tối thiểu.";
    public static final String STOCK_ABOVE_MAX = "Tồn kho sau thao tác vượt quá mức tồn tối đa.";

    // customer
    public static final String CUSTOMER_NOT_FOUND = "Không tìm thấy khách hàng.";
    public static final String CUSTOMER_EMPTY_IDS = "Vui lòng chọn ít nhất một khách hàng.";
    public static final String CUSTOMER_CODE_EXISTS = "Mã khách hàng đã tồn tại.";
    public static final String CUSTOMER_INVALID_CODE_SIZE = "Mã khách hàng không được vượt quá 64 ký tự.";
    public static final String CUSTOMER_INVALID_PHONE_SIZE = "Số điện thoại khách hàng không được vượt quá 15 ký tự.";

    // money
    public static final String MONEY_NOT_FOUND = "Không tìm thấy phiếu tiền.";
    public static final String MONEY_EMPTY_IDS = "Vui lòng chọn ít nhất một phiếu tiền.";
    public static final String MONEY_INVALID_AMOUNT = "Số tiền phải là số nguyên khác 0 và không quá 15 chữ số.";
    public static final String MONEY_INVALID_DEBT = "Công nợ phải là số nguyên không quá 15 chữ số.";
    public static final String MONEY_INVALID_CREATED_AT = "Năm của thời gian phiếu tiền phải từ 1 đến 9999.";
    public static final String MONEY_DEBT_UNCHANGED = "Công nợ mới bằng công nợ hiện tại.";
    public static final String MONEY_BELONGS_TO_SALE_ORDER = "Không thể sửa hoặc xóa phiếu tiền thuộc đơn hàng, vui lòng sửa, hủy hoặc xóa đơn hàng.";

    // sale order
    public static final String SALE_ORDER_NOT_FOUND = "Không tìm thấy đơn hàng.";
    public static final String SALE_ORDER_EMPTY_IDS = "Vui lòng chọn ít nhất một đơn hàng.";
    public static final String SALE_ORDER_EMPTY_PRODUCTS = "Đơn hàng phải có ít nhất một sản phẩm.";
    public static final String SALE_ORDER_EMPTY_PRODUCT = "Sản phẩm trong đơn không được để trống.";
    public static final String SALE_ORDER_PRODUCT_NOT_FOUND = "Không tìm thấy dòng sản phẩm trong đơn.";
    public static final String SALE_ORDER_PRODUCT_DUPLICATED = "Mỗi sản phẩm chỉ được xuất hiện một lần trong đơn.";
    public static final String SALE_ORDER_INVALID_QUANTITY = "Số lượng phải là số nguyên từ 1 đến 1.000.000.000.";
    public static final String SALE_ORDER_INVALID_PRODUCT_DISCOUNT = "Giảm giá sản phẩm phải từ 0 đến thành tiền của sản phẩm.";
    public static final String SALE_ORDER_INVALID_DISCOUNT = "Giảm giá đơn không được lớn hơn tổng tiền hàng.";
    public static final String SALE_ORDER_INVALID_NOTE_SIZE = "Ghi chú không được vượt quá 255 ký tự.";
    public static final String SALE_ORDER_INVALID_STATUS = "Chỉ được tạo đơn chờ xác nhận hoặc đã thanh toán.";
    public static final String SALE_ORDER_NOT_PENDING = "Chỉ xác nhận được đơn đang chờ xác nhận.";
    public static final String SALE_ORDER_CANCELLED = "Đơn hàng đã hủy, chỉ có thể xóa.";
    public static final String SALE_ORDER_INVALID_CREATED_AT = "Năm của ngày tạo đơn phải từ 1 đến 9999.";
    public static final String SALE_ORDER_TOO_LARGE = "Giá trị đơn hàng vượt quá giới hạn cho phép.";

    // statistic
    public static final String STATISTIC_EMPTY_DATE = "Khoảng thời gian thống kê không được để trống.";
    public static final String STATISTIC_INVALID_DATE = "Năm của khoảng thời gian thống kê phải từ 1 đến 9999.";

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
    public static final String EXCEL_EXPORT_EMPTY = "Không có sản phẩm nào phù hợp để xuất.";
    public static final String EXCEL_EXPORT_TOO_MANY_ROWS = "Mỗi lần chỉ được xuất tối đa 10.000 dòng, vui lòng lọc bớt sản phẩm.";
    public static final String EXCEL_REQUIRED = "Không được để trống.";
    public static final String EXCEL_INVALID_TEXT_SIZE = "Không được vượt quá 255 ký tự.";
    public static final String EXCEL_INVALID_NUMBER = "Phải là số nguyên, tối đa 15 chữ số, không có dấu phân cách.";
    public static final String EXCEL_INVALID_BOOLEAN = "Chỉ được nhập Có hoặc Không.";
    public static final String EXCEL_DUPLICATED_CODE = "Mã sản phẩm bị trùng trong file.";

    // ai
    public static final String AI_NOT_CONFIGURED = "Cửa hàng chưa có API key cho AI, vui lòng nhập ở mục Nhiều hơn > AI.";
    public static final String AI_EMPTY_KEY = "Cửa hàng chưa có API key, vui lòng nhập API key.";
    public static final String AI_INVALID_KEY = "API key không hợp lệ.";
    public static final String AI_INVALID_MODEL = "Vui lòng chọn model AI.";
    public static final String AI_INVALID_IMAGE_COUNT = "Vui lòng chọn từ 1 đến 5 ảnh.";
    public static final String AI_INVALID_IMAGE_SIZE = "Tổng dung lượng ảnh không được vượt quá 14MB.";
    public static final String AI_QUOTA_EXCEEDED = "Đã hết lượt dùng AI, vui lòng thử lại sau.";
    public static final String AI_ERROR = "Không gọi được AI, vui lòng kiểm tra API key, model hoặc thử lại sau.";
    public static final String AI_BUSY = "AI đang quá tải hoặc phản hồi quá lâu, vui lòng thử lại sau.";
    public static final String AI_INVALID_RESPONSE = "AI không đọc được ảnh này, vui lòng thử ảnh khác.";
    public static final String AI_TOO_LONG = "Ảnh có quá nhiều sản phẩm, vui lòng chia thành nhiều lần.";
    public static final String AI_EMPTY_PRODUCTS = "Không tìm thấy sản phẩm nào trong ảnh.";

    // cache
    public static final String CACHE_ERROR = "Không thể kết nối bộ nhớ đệm, vui lòng thử lại sau.";

    // storage
    public static final String IMAGE_EMPTY = "Ảnh không được để trống.";
    public static final String IMAGE_INVALID_SIZE = "Ảnh không được vượt quá 5MB.";
    public static final String IMAGE_INVALID_TYPE = "Ảnh phải có định dạng JPG, PNG hoặc WEBP.";
    public static final String STORAGE_ERROR = "Không thể xử lý tệp, vui lòng thử lại sau.";

    // filter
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
}
