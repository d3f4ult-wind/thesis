package com.thesis.backend.shared.filter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.shared.constant.ErrorMessage;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * BIẾN ĐIỀU KIỆN LỌC TRÊN MÀN HÌNH THÀNH CÂU SQL, dùng chung cho mọi danh sách.
 *
 * Đi theo ba bước: kiểm tra tên cột có được phép không (FilterConfig) -> đổi giá trị về đúng kiểu (FilterValueParser) ->
 * ghép thành điều kiện WHERE.
 *
 * Chống chèn SQL: chữ người dùng gõ luôn đi qua tham số của câu lệnh chứ không nối chuỗi. Dấu % và _ là ký tự đặc biệt của
 * LIKE nên được thêm dấu chéo ngược phía trước (hàm escapeLike), gõ "100%" là tìm đúng "100%".
 *
 * Cú pháp: Specification là một mảnh điều kiện WHERE, nối thêm mảnh khác bằng .and(...). Predicate là một điều kiện,
 * CriteriaBuilder (cb) là hộp đồ nghề để tạo ra các điều kiện đó.
 */
public final class SpecificationBuilder {
    public static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final String ID_PATH = "id";
    public static final char LIKE_ESCAPE = '\\';

    /** Hàm trong database (V0018): đổi về chữ thường và bỏ dấu, "Vòi Sen" -> "voi sen", "Đèn" -> "den". */
    private static final String SEARCH_FUNCTION = "f_search_text";

    /** Tối đa 10 chữ, phần còn lại coi là một chữ. Không giới hạn thì gõ cả trăm chữ sẽ thành câu SQL rất nặng. */
    private static final int MAX_KEYWORD_WORDS = 10;

    private SpecificationBuilder() {
    }

    private record ResolvedFilter(FilterField field, FilterType type, FilterValueKind kind, Object value,
            List<Object> values) {
    }

    /**
     * Ghép ô tìm kiếm, khoảng ngày và các điều kiện lọc thành một câu WHERE.
     *
     * @throws ResponseStatusException 400 khi lọc theo cột không được phép, hoặc giá trị sai kiểu
     */
    public static <T> Specification<T> build(TableFilterRequest request, FilterConfig config) {
        List<ResolvedFilter> filters = resolveFilters(request.getFilters(), config);
        LocalDate fromDate = request.getFromDate();
        LocalDate toDate = request.getToDate();
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_DATE_RANGE);
        }
        FilterField dateField = (fromDate != null || toDate != null) ? resolveDateField(config) : null;
        List<FilterField> keywordFields = resolveKeywordFields(config);
        String keyword = normalizeKeyword(request.getKeyword());

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (fromDate != null) {
                predicates.add(
                        compareDate(getPath(root, dateField.path()), cb, dateField.type(), FilterType.GTE, fromDate));
            }
            if (toDate != null) {
                predicates.add(
                        compareDate(getPath(root, dateField.path()), cb, dateField.type(), FilterType.LTE, toDate));
            }
            if (keyword != null && !keywordFields.isEmpty()) {
                // Tìm theo từng chữ: gõ "gach 60" vẫn ra "Gạch lát nền 60x60". Chữ nào cũng phải có mặt, ở cột nào cũng được
                for (String word : keyword.split("\\s+", MAX_KEYWORD_WORDS)) {
                    String pattern = "%" + escapeLike(word) + "%";
                    predicates.add(cb.or(keywordFields.stream()
                            .map(field -> like(getPath(root, field.path()), cb, pattern))
                            .toArray(Predicate[]::new)));
                }
            }
            for (ResolvedFilter filter : filters) {
                predicates.add(toPredicate(root, cb, filter));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /**
     * Trang mấy, mỗi trang bao nhiêu dòng, xếp theo cột nào.
     * Luôn xếp thêm theo id ở cuối: hai món cùng giá mà không có id phân định thì qua trang 2 có món hiện lại, có món mất.
     */
    public static Pageable toPageable(PagingRequest request, FilterConfig config) {
        Sort sort = config.defaultSort() != null ? config.defaultSort() : Sort.unsorted();
        SortItem item = request.getSort();
        if (item != null) {
            FilterField field = config.fields().get(item.getName());
            if (field == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_SORT);
            }
            Sort.Direction direction = item.getDirection() != null ? item.getDirection() : Sort.Direction.ASC;
            sort = Sort.by(direction, field.path());
        }
        if (sort.getOrderFor(ID_PATH) == null) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, ID_PATH));
        }
        return PageRequest.of(request.getPageIndex() - 1, request.getPageSize(), sort);
    }

    public static String toContainPattern(String keyword) {
        return "%" + escapeLike(keyword.trim().toLowerCase(Locale.ROOT)) + "%";
    }

    /**
     * Điều kiện "cột này có chứa chữ kia", không phân biệt hoa thường và dấu.
     *
     * Ví dụ: likeText(cb, cột tên, "%voi sen%") tìm ra "Vòi sen inox".
     *
     * Lý do bỏ dấu CẢ HAI bên: người dùng có thể gõ có dấu ("vòi sen") hoặc không ("voi sen"), bên nào cũng phải ra.
     *
     * @param pattern mẫu LIKE đã có dấu % ở hai đầu (tạo bằng toContainPattern)
     */
    public static Predicate likeText(CriteriaBuilder cb, Expression<String> column, String pattern) {
        // cb.function("tên hàm", kiểu trả về, tham số...) = gọi hàm có sẵn trong PostgreSQL
        return cb.like(cb.function(SEARCH_FUNCTION, String.class, column),
                cb.function(SEARCH_FUNCTION, String.class, cb.literal(pattern)), LIKE_ESCAPE);
    }

    private static List<ResolvedFilter> resolveFilters(List<FilterItem> items, FilterConfig config) {
        List<ResolvedFilter> result = new ArrayList<>();
        if (items == null) {
            return result;
        }
        for (FilterItem item : items) {
            FilterField field = config.fields().get(item.getName());
            if (field == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_FIELD);
            }
            FilterValueKind kind = FilterValueParser.kindOf(field.type());
            if (!isSupported(item.getType(), kind)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_TYPE);
            }
            result.add(switch (item.getType()) {
                case NULL, NOT_NULL -> new ResolvedFilter(field, item.getType(), kind, null, List.of());
                case IN, NOT_IN ->
                    new ResolvedFilter(field, item.getType(), kind, null, parseValues(item.getValues(), field));
                default -> new ResolvedFilter(field, item.getType(), kind,
                        FilterValueParser.parse(item.getValue(), field.type()), List.of());
            });
        }
        return result;
    }

    private static List<Object> parseValues(List<String> rawValues, FilterField field) {
        if (rawValues == null || rawValues.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_VALUE);
        }
        List<Object> values = new ArrayList<>();
        for (String raw : rawValues) {
            values.add(FilterValueParser.parse(raw, field.type()));
        }
        return values;
    }

    private static boolean isSupported(FilterType type, FilterValueKind kind) {
        return switch (type) {
            case NULL, NOT_NULL, EQUAL, NOT_EQUAL -> true;
            case CONTAIN, NOT_CONTAIN, START_WITH, END_WITH -> kind == FilterValueKind.STRING;
            case LT, LTE, GT, GTE -> kind == FilterValueKind.NUMBER
                    || kind == FilterValueKind.DATE
                    || kind == FilterValueKind.DATETIME;
            case IN, NOT_IN -> kind == FilterValueKind.STRING
                    || kind == FilterValueKind.NUMBER
                    || kind == FilterValueKind.UUID
                    || kind == FilterValueKind.ENUM;
        };
    }

    private static FilterField resolveDateField(FilterConfig config) {
        FilterField field = config.dateField() != null ? config.fields().get(config.dateField()) : null;
        if (field == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_FIELD);
        }
        FilterValueKind kind = FilterValueParser.kindOf(field.type());
        if (kind != FilterValueKind.DATE && kind != FilterValueKind.DATETIME) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessage.FILTER_INVALID_CONFIG);
        }
        return field;
    }

    private static List<FilterField> resolveKeywordFields(FilterConfig config) {
        List<FilterField> result = new ArrayList<>();
        if (config.keywordFields() == null) {
            return result;
        }
        for (String name : config.keywordFields()) {
            FilterField field = config.fields().get(name);
            if (field == null || field.type() != String.class) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessage.FILTER_INVALID_CONFIG);
            }
            result.add(field);
        }
        return result;
    }

    private static String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim().toLowerCase(Locale.ROOT);
    }

    private static Predicate toPredicate(Root<?> root, CriteriaBuilder cb, ResolvedFilter filter) {
        Path<Object> path = getPath(root, filter.field().path());
        return switch (filter.type()) {
            case NULL -> cb.isNull(path);
            case NOT_NULL -> cb.isNotNull(path);
            case EQUAL -> equal(path, cb, filter);
            case NOT_EQUAL -> orNull(path, cb, cb.not(equal(path, cb, filter)));
            case CONTAIN -> like(path, cb, "%" + escapeLike((String) filter.value()) + "%");
            case NOT_CONTAIN ->
                orNull(path, cb, cb.not(like(path, cb, "%" + escapeLike((String) filter.value()) + "%")));
            case START_WITH -> like(path, cb, escapeLike((String) filter.value()) + "%");
            case END_WITH -> like(path, cb, "%" + escapeLike((String) filter.value()));
            case LT, LTE, GT, GTE -> compare(path, cb, filter);
            case IN -> in(path, cb, filter);
            case NOT_IN -> orNull(path, cb, cb.not(in(path, cb, filter)));
        };
    }

    private static Predicate equal(Path<Object> path, CriteriaBuilder cb, ResolvedFilter filter) {
        return switch (filter.kind()) {
            case STRING -> cb.equal(cb.lower(cb.trim(asString(path))), filter.value());
            case DATE, DATETIME ->
                compareDate(path, cb, filter.field().type(), FilterType.EQUAL, (LocalDate) filter.value());
            default -> cb.equal(path, filter.value());
        };
    }

    private static Predicate like(Path<Object> path, CriteriaBuilder cb, String pattern) {
        return likeText(cb, asString(path), pattern);
    }

    private static Predicate in(Path<Object> path, CriteriaBuilder cb, ResolvedFilter filter) {
        Expression<?> expression = filter.kind() == FilterValueKind.STRING ? cb.lower(cb.trim(asString(path))) : path;
        return expression.in(filter.values());
    }

    private static Predicate orNull(Path<Object> path, CriteriaBuilder cb, Predicate predicate) {
        return cb.or(cb.isNull(path), predicate);
    }

    @SuppressWarnings("rawtypes")
    private static Predicate compare(Path<Object> path, CriteriaBuilder cb, ResolvedFilter filter) {
        if (filter.kind() == FilterValueKind.DATE || filter.kind() == FilterValueKind.DATETIME) {
            return compareDate(path, cb, filter.field().type(), filter.type(), (LocalDate) filter.value());
        }
        return compareValue(cb, asComparable(path), filter.type(), (Comparable) filter.value());
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    /** So ngày với cột có cả giờ. "Tới ngày 27/12" nghĩa là hết ngày 27, nên so với 0 giờ ngày 28 giờ Việt Nam. */
    private static Predicate compareDate(Path<Object> path, CriteriaBuilder cb, Class<?> columnType, FilterType type,
            LocalDate date) {
        Expression<Comparable> expression = asComparable(path);
        if (columnType == LocalDate.class) {
            if (type == FilterType.EQUAL) {
                return cb.equal(path, date);
            }
            return compareValue(cb, expression, type, date);
        }
        Comparable start = startOfDay(columnType, date);
        Comparable nextStart = startOfDay(columnType, date.plusDays(1));
        return switch (type) {
            case EQUAL -> cb.and(cb.greaterThanOrEqualTo(expression, start), cb.lessThan(expression, nextStart));
            case LT -> cb.lessThan(expression, start);
            case LTE -> cb.lessThan(expression, nextStart);
            case GT -> cb.greaterThanOrEqualTo(expression, nextStart);
            case GTE -> cb.greaterThanOrEqualTo(expression, start);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_TYPE);
        };
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static Predicate compareValue(CriteriaBuilder cb, Expression<Comparable> expression, FilterType type,
            Comparable value) {
        return switch (type) {
            case LT -> cb.lessThan(expression, value);
            case LTE -> cb.lessThanOrEqualTo(expression, value);
            case GT -> cb.greaterThan(expression, value);
            case GTE -> cb.greaterThanOrEqualTo(expression, value);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.FILTER_INVALID_TYPE);
        };
    }

    @SuppressWarnings("rawtypes")
    private static Comparable startOfDay(Class<?> columnType, LocalDate date) {
        if (columnType == OffsetDateTime.class) {
            return date.atStartOfDay(VN_ZONE).toOffsetDateTime();
        }
        return date.atStartOfDay();
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    @SuppressWarnings("unchecked")
    /** Đi theo đường dẫn có dấu chấm: "product.name" là tên của sản phẩm nằm trong dòng này. */
    private static Path<Object> getPath(Root<?> root, String path) {
        Path<?> current = root;
        for (String part : path.split("\\.")) {
            current = current.get(part);
        }
        return (Path<Object>) current;
    }

    @SuppressWarnings("unchecked")
    private static Expression<String> asString(Path<?> path) {
        return (Expression<String>) (Expression<?>) path;
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static Expression<Comparable> asComparable(Path<?> path) {
        return (Expression<Comparable>) (Expression<?>) path;
    }
}
