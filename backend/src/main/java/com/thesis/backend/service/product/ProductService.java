package com.thesis.backend.service.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.product.request.ProductActiveRequest;
import com.thesis.backend.dto.product.request.ProductAttributeCreateRequest;
import com.thesis.backend.dto.product.request.ProductAttributeSelectionRequest;
import com.thesis.backend.dto.product.request.ProductCreateRequest;
import com.thesis.backend.dto.product.request.ProductStockStatusRequest;
import com.thesis.backend.dto.product.request.ProductUpdateRequest;
import com.thesis.backend.dto.product.request.ProductVariantCreateRequest;
import com.thesis.backend.dto.product.response.ProductAttributeResponse;
import com.thesis.backend.dto.product.response.ProductDetailResponse;
import com.thesis.backend.dto.product.response.ProductImageResponse;
import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.product.ProductAttribute;
import com.thesis.backend.entity.product.ProductAttributeLink;
import com.thesis.backend.entity.product.ProductAttributeLinkId;
import com.thesis.backend.entity.product.ProductAttributeValue;
import com.thesis.backend.entity.product.ProductCategory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.entity.supplier.Supplier;
import com.thesis.backend.mapper.product.ProductMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductAttributeLinkRepository;
import com.thesis.backend.repository.product.ProductAttributeRepository;
import com.thesis.backend.repository.product.ProductAttributeValueRepository;
import com.thesis.backend.repository.product.ProductCategoryRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.repository.supplier.SupplierRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.service.storage.ImageService;
import com.thesis.backend.service.supplier.SupplierService.SupplierServiceExtension;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.EStorageFolder;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;
import com.thesis.backend.shared.util.Money;

import lombok.RequiredArgsConstructor;

/**
 * SẢN PHẨM: danh sách hàng, giá bán, giá nhập, ngưỡng sắp hết, ngừng kinh doanh.
 *
 * Hai điều không có ở đây, và là cố ý:
 *   - Không sửa được tồn kho. Muốn đổi tồn thì nhập hàng hoặc kiểm kê, để sổ kho luôn có lý do.
 *   - Không xoá hẳn được sản phẩm. Chỉ ngừng kinh doanh, vì đơn cũ và sổ kho vẫn phải tra được món đó.
 */
@Service
@RequiredArgsConstructor
public class ProductService {
    private static final String CODE_PREFIX = "SP";

    private final ProductRepository _productRepository;
    private final ProductCategoryRepository _productCategoryRepository;
    private final ProductAttributeRepository _productAttributeRepository;
    private final ProductAttributeValueRepository _productAttributeValueRepository;
    private final ProductAttributeLinkRepository _productAttributeLinkRepository;
    private final ProductMapper _productMapper;
    private final SupplierRepository _supplierRepository;
    private final ShopRepository _shopRepository;
    private final StockRepository _stockRepository;
    private final AccountRepository _accountRepository;
    private final CodeService _codeService;
    private final ImageService _imageService;
    private final ActionHistoryService _actionHistoryService;

    /**
     * Danh sách sản phẩm kèm tồn kho hiện tại. Trang bán hàng và trang sản phẩm đều gọi hàm này.
     * Nhân viên không nhận được giá nhập, và cũng không được lọc hay sắp xếp theo giá nhập.
     */
    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);
        boolean canSeeCost = ShopServiceExtension.isManager(_shopRepository, user, shopId);
        ProductServiceExtension.checkCostFilter(request, canSeeCost);

        Specification<Product> filter = SpecificationBuilder.build(request, ProductFilterConfig.CONFIG);
        Specification<Product> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, ProductFilterConfig.CONFIG);
        Page<Product> page = _productRepository.findAll(specification, pageable);
        return PagedResponse.of(page, products -> {
            List<ProductResponse> responses = ProductServiceExtension.toResponses(_productAttributeLinkRepository,
                    _stockRepository, _productMapper, products);
            if (!canSeeCost) {
                responses.forEach(response -> response.setCostPrice(null));
            }
            return responses;
        });
    }

    /** Chi tiết một sản phẩm kèm thuộc tính và biến thể. Chỉ chủ xem, vì trang này để sửa. */
    @Transactional(readOnly = true)
    public ProductDetailResponse get(UserHeader user, UUID shopId, UUID productId) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Product product = ProductServiceExtension.getProduct(_productRepository, shopId, productId);
        UUID rootId = ProductServiceExtension.getRootId(product);

        Map<UUID, List<ProductAttributeValue>> values = _productAttributeValueRepository.findByProductId(rootId)
                .stream()
                .collect(Collectors.groupingBy(value -> value.getAttribute().getId()));
        List<ProductAttributeResponse> attributes = _productAttributeRepository
                .findByProductIdOrderByCreatedAt(rootId)
                .stream()
                .map(attribute -> _productMapper.toAttributeResponse(attribute,
                        values.getOrDefault(attribute.getId(), List.of())))
                .toList();

        return ProductDetailResponse.builder()
                .product(ProductServiceExtension.toResponse(_productAttributeLinkRepository, _stockRepository,
                        _productMapper, product))
                .attributes(attributes)
                .variants(ProductServiceExtension.toResponses(_productAttributeLinkRepository, _stockRepository,
                        _productMapper, _productRepository.findByParentIdOrderByCreatedAt(productId)))
                .build();
    }

    /**
     * Tạo sản phẩm, có thể kèm thuộc tính và nhiều biến thể trong một lần. Có tồn ban đầu thì ghi luôn vào sổ kho.
     *
     * Ví dụ: "Gạch lát nền", bán 180.000, nhập 140.000, đơn vị m², tồn 20,5 -> sổ kho có dòng "Tồn ban đầu +20,5".
     *
     * @throws ResponseStatusException 409 trùng mã sản phẩm; 400 biến thể hoặc thuộc tính không hợp lệ
     */
    @Transactional
    public ProductResponse create(UserHeader user, UUID shopId, ProductCreateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        // Bước 1: có parent_id thì đây là một biến thể. Biến thể không được có biến thể con
        Product parent = request.getParentId() == null
                ? null
                : ProductServiceExtension.getProduct(_productRepository, shopId, request.getParentId());
        if (parent != null && parent.getParent() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_INVALID_PARENT);
        }
        List<ProductVariantCreateRequest> variantRequests = ProductServiceExtension.orEmpty(request.getVariants());
        if (parent != null && (!variantRequests.isEmpty()
                || !ProductServiceExtension.orEmpty(request.getAttributes()).isEmpty()
                || !ProductServiceExtension.orEmpty(request.getAttributeValues()).isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_VARIANT_NESTED);
        }

        // Bước 2: chuẩn bị mã. Ô mã nào để trống thì máy tự sinh SP000001, SP000002...
        List<String> rawCodes = new ArrayList<>();
        rawCodes.add(request.getCode());
        variantRequests.forEach(variant -> rawCodes.add(variant.getCode()));
        List<String> codes = ProductServiceExtension.resolveCodes(_productRepository, _codeService, shopId, rawCodes);

        // Bước 3: tạo sản phẩm
        Supplier supplier = SupplierServiceExtension.resolveActive(_supplierRepository, shopId,
                request.getSupplierId());
        Product product = Product.builder()
                .shop(shop)
                .parent(parent)
                .supplier(supplier)
                .name(request.getName().trim())
                .description(request.getDescription())
                .salePrice(request.getSalePrice())
                .costPrice(request.getCostPrice())
                .unitName(ProductServiceExtension.resolveUnitName(request.getUnitName()))
                .minStock(ProductServiceExtension.resolveMinStock(request.getMinStock()))
                .hasStock(request.getHasStock() == null || request.getHasStock())
                .imageUrl(ProductServiceExtension.resolveImageUrl(shopId, request.getImageUrl()))
                .productCategory(parent != null
                        ? parent.getProductCategory()
                        : ProductServiceExtension.resolveCategory(_productCategoryRepository, shopId,
                                request.getProductCategoryId()))
                .code(codes.getFirst())
                .build();
        List<ProductAttributeValue> values = ProductServiceExtension.resolveValues(_productAttributeValueRepository,
                parent == null ? null : parent.getId(),
                request.getAttributeValueIds());
        product = ProductServiceExtension.save(_productRepository, product);

        // Bước 4: sản phẩm gốc thì tạo thuộc tính, rồi tới các biến thể
        List<Product> variants = List.of();
        if (parent == null) {
            Map<String, Map<String, ProductAttributeValue>> attributes = ProductServiceExtension.createAttributes(
                    _productAttributeRepository, _productAttributeValueRepository, product,
                    ProductServiceExtension.orEmpty(request.getAttributes()));
            values = ProductServiceExtension.selectValues(attributes, request.getAttributeValues());
            variants = ProductServiceExtension.createVariants(_productRepository, _productAttributeLinkRepository,
                    product, variantRequests, codes.subList(1, codes.size()), attributes);
        }
        ProductServiceExtension.saveLinks(_productAttributeLinkRepository, product.getId(), values);

        // Bước 5: ghi nhật ký và tồn ban đầu
        String info = ProductServiceExtension.toHistoryInfo(product, values);
        if (!variants.isEmpty()) {
            info += "\nBiến thể: " + variants.stream()
                    .map(variant -> variant.getName() + " (" + variant.getCode() + ")")
                    .collect(Collectors.joining(", "));
        }
        _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, product.getId(), ActionMessage.CREATE, info);

        StockServiceExtension.createInitial(_stockRepository, _accountRepository, user, product, request.getStock());
        for (int i = 0; i < variants.size(); i++) {
            StockServiceExtension.createInitial(_stockRepository, _accountRepository, user, variants.get(i),
                    variantRequests.get(i).getStock());
        }

        return _productMapper.toResponse(product, ProductServiceExtension.toIds(values),
                request.getStock() == null ? BigDecimal.ZERO : request.getStock());
    }

    /**
     * Sửa thông tin sản phẩm. Đổi giá thì nhật ký ghi rõ giá cũ và giá mới. Đơn đã bán không bị ảnh hưởng.
     *
     * @throws ResponseStatusException 409 khi giá vừa bị người khác đổi trong lúc form đang mở, hoặc trùng mã
     */
    @Transactional
    public ProductResponse update(UserHeader user, UUID shopId, UUID productId, ProductUpdateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        // Bước 1: khoá sản phẩm (và các biến thể, vì đổi danh mục là đổi cả biến thể) theo thứ tự id
        Set<UUID> lockedIds = new HashSet<>(Set.of(productId));
        _productRepository.findByParentIdOrderByCreatedAt(productId)
                .forEach(variant -> lockedIds.add(variant.getId()));
        Map<UUID, Product> locked = StockServiceExtension.lockProducts(_productRepository, shopId, lockedIds);
        Product product = locked.get(productId);

        // Bước 2: form mở từ 9 giờ, 10 giờ có người nhập hàng làm giá nhập đổi, 11 giờ mới bấm Lưu.
        // Không kiểm tra thì giá cũ trong form đè mất giá mới
        if (!product.getSalePrice().equals(request.getExpectedSalePrice())
                || !product.getCostPrice().equals(request.getExpectedCostPrice())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_PRICE_CHANGED);
        }
        String oldInfo = ProductServiceExtension.toHistoryInfo(product,
                ProductServiceExtension.getValues(_productAttributeValueRepository, _productAttributeLinkRepository,
                        productId));

        // Bước 3: mã, danh mục, nhà phân phối, thuộc tính
        String code = request.getCode() == null ? "" : request.getCode().trim();
        if (!code.isEmpty() && !code.equals(product.getCode())) {
            product.setCode(ProductServiceExtension.resolveCodes(_productRepository, _codeService, shopId,
                    List.of(code)).getFirst());
        }
        ProductCategory category = product.getParent() != null
                ? product.getParent().getProductCategory()
                : ProductServiceExtension.resolveCategory(_productCategoryRepository, shopId,
                        request.getProductCategoryId());
        Supplier supplier = SupplierServiceExtension.resolve(_supplierRepository, shopId, request.getSupplierId(),
                product.getSupplier());
        List<ProductAttributeValue> values = ProductServiceExtension.resolveValues(_productAttributeValueRepository,
                ProductServiceExtension.getRootId(product), request.getAttributeValueIds());

        // Bước 4: chép dữ liệu mới vào rồi lưu
        _productMapper.update(request, product);
        product.setImageUrl(ProductServiceExtension.resolveImageUrl(shopId, request.getImageUrl()));
        product.setProductCategory(category);
        product.setSupplier(supplier);
        product.setUnitName(ProductServiceExtension.resolveUnitName(request.getUnitName()));
        product.setMinStock(ProductServiceExtension.resolveMinStock(request.getMinStock()));
        if (request.getHasStock() != null) {
            product.setHasStock(request.getHasStock());
        }
        locked.values().stream()
                .filter(item -> item.getParent() != null && item.getParent().getId().equals(productId))
                .forEach(variant -> variant.setProductCategory(category));
        product = ProductServiceExtension.save(_productRepository, product);
        ProductServiceExtension.saveLinks(_productAttributeLinkRepository, productId, values);

        String newInfo = ProductServiceExtension.toHistoryInfo(product, values);
        if (!oldInfo.equals(newInfo)) {
            boolean isPriceChanged = !request.getExpectedSalePrice().equals(product.getSalePrice())
                    || !request.getExpectedCostPrice().equals(product.getCostPrice());
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, productId,
                    isPriceChanged ? ActionMessage.PRICE_CHANGE : ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
        }

        return _productMapper.toResponse(product, ProductServiceExtension.toIds(values),
                StockServiceExtension.getCurrentStock(_stockRepository, productId));
    }

    /** Bật hoặc tắt theo dõi tồn. Tắt cho thứ không đếm được như công lắp đặt; bán món đó thì kho không trừ. */
    @Transactional
    public ProductResponse updateStockStatus(UserHeader user, UUID shopId, UUID productId,
            ProductStockStatusRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Product product = StockServiceExtension.getProductForUpdate(_productRepository, shopId, productId);
        List<ProductAttributeValue> values = ProductServiceExtension.getValues(_productAttributeValueRepository,
                _productAttributeLinkRepository, productId);
        if (!product.getHasStock().equals(request.getHasStock())) {
            String oldInfo = ProductServiceExtension.toHistoryInfo(product, values);
            product.setHasStock(request.getHasStock());
            product = ProductServiceExtension.save(_productRepository, product);
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, productId, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo,
                            ProductServiceExtension.toHistoryInfo(product, values)));
        }

        return _productMapper.toResponse(product, ProductServiceExtension.toIds(values),
                StockServiceExtension.getCurrentStock(_stockRepository, productId));
    }

    /**
     * Ngừng kinh doanh, hoặc kinh doanh lại, một hay nhiều sản phẩm.
     *
     * Ngừng sản phẩm gốc thì các biến thể của nó cũng ngừng theo. Mở lại thì mở từng cái, vì có thể chỉ bán lại
     * một kích thước.
     *
     * @throws ResponseStatusException 409 khi mở lại một biến thể mà sản phẩm gốc vẫn đang ngừng
     */
    @Transactional
    public boolean updateActive(UserHeader user, UUID shopId, ProductActiveRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Set<UUID> ids = new HashSet<>(request.getIds());
        if (!request.getIsActive()) {
            _productRepository.findByParentIdIn(request.getIds()).forEach(variant -> ids.add(variant.getId()));
        }
        Map<UUID, Product> products = StockServiceExtension.lockProducts(_productRepository, shopId, ids);
        for (Product product : products.values()) {
            Product parent = product.getParent();
            if (request.getIsActive() && parent != null && !parent.getIsActive() && !ids.contains(parent.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_PARENT_INACTIVE);
            }
        }
        for (Product product : products.values()) {
            if (product.getIsActive().equals(request.getIsActive())) {
                continue;
            }
            product.setIsActive(request.getIsActive());
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, product.getId(),
                    request.getIsActive() ? ActionMessage.ACTIVATE : ActionMessage.DEACTIVATE,
                    "Sản phẩm: " + product.getName() + " (" + product.getCode() + ")");
        }

        return true;
    }

    public ProductImageResponse uploadImage(UserHeader user, UUID shopId, MultipartFile file) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return new ProductImageResponse(_imageService.upload(EStorageFolder.PRODUCT, shopId.toString(), file));
    }

    /** Các hàm phụ của ProductService, nhập Excel và kho cũng dùng lại. */
    public static class ProductServiceExtension {
        private static final String COST_FIELD = "cost_price";

        private ProductServiceExtension() {
        }

        /**
         * Chặn nhân viên lọc hoặc sắp xếp theo giá nhập.
         *
         * Lý do: giấu con số thôi chưa đủ. Cho lọc "giá nhập > 100.000" rồi "giá nhập > 150.000" thì thử vài lần là
         * đoán ra đúng giá nhập.
         *
         * @throws ResponseStatusException 403 khi nhân viên lọc theo giá nhập
         */
        public static void checkCostFilter(TableFilterRequest request, boolean canSeeCost) {
            if (canSeeCost) {
                return;
            }
            boolean isSorted = request.getSort() != null && COST_FIELD.equals(request.getSort().getName());
            boolean isFiltered = request.getFilters() != null
                    && request.getFilters().stream().anyMatch(item -> COST_FIELD.equals(item.getName()));
            if (isSorted || isFiltered) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ErrorMessage.SHOP_FORBIDDEN);
            }
        }

        public static String resolveUnitName(String unitName) {
            return unitName == null || unitName.isBlank() ? Product.DEFAULT_UNIT_NAME : unitName.trim();
        }

        public static BigDecimal resolveMinStock(BigDecimal minStock) {
            return minStock == null ? BigDecimal.ZERO : minStock;
        }

        public static Product getProduct(ProductRepository productRepository, UUID shopId, UUID productId) {
            return productRepository.findByIdAndShopId(productId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_NOT_FOUND));
        }

        public static Product getRootProduct(ProductRepository productRepository, UUID shopId, UUID productId) {
            Product product = getProduct(productRepository, shopId, productId);
            if (product.getParent() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_NOT_ROOT);
            }
            return product;
        }

        public static Product save(ProductRepository productRepository, Product product) {
            try {
                return productRepository.saveAndFlush(product);
            } catch (DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_CODE_EXISTS);
            }
        }

        public static Map<String, Map<String, ProductAttributeValue>> createAttributes(
                ProductAttributeRepository productAttributeRepository,
                ProductAttributeValueRepository productAttributeValueRepository, Product product,
                List<ProductAttributeCreateRequest> requests) {
            Map<String, Map<String, ProductAttributeValue>> attributes = new HashMap<>();
            for (ProductAttributeCreateRequest request : requests) {
                ProductAttribute attribute = productAttributeRepository.save(ProductAttribute.builder()
                        .shop(product.getShop())
                        .product(product)
                        .name(request.getName().trim())
                        .build());

                Map<String, ProductAttributeValue> values = new HashMap<>();
                for (String rawValue : orEmpty(request.getValues())) {
                    ProductAttributeValue value = productAttributeValueRepository.save(ProductAttributeValue.builder()
                            .shop(product.getShop())
                            .attribute(attribute)
                            .value(rawValue.trim())
                            .build());
                    if (values.put(value.getValue(), value) != null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                ErrorMessage.PRODUCT_ATTRIBUTE_DUPLICATED);
                    }
                }

                if (attributes.put(attribute.getName(), values) != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.PRODUCT_ATTRIBUTE_DUPLICATED);
                }
            }
            return attributes;
        }

        public static List<Product> createVariants(ProductRepository productRepository,
                ProductAttributeLinkRepository productAttributeLinkRepository, Product root,
                List<ProductVariantCreateRequest> requests, List<String> codes,
                Map<String, Map<String, ProductAttributeValue>> attributes) {
            List<Product> variants = new ArrayList<>();
            List<List<ProductAttributeValue>> values = new ArrayList<>();
            for (int i = 0; i < requests.size(); i++) {
                ProductVariantCreateRequest request = requests.get(i);
                Product variant = Product.builder()
                        .shop(root.getShop())
                        .parent(root)
                        .productCategory(root.getProductCategory())
                        .supplier(root.getSupplier())
                        .unitName(request.getUnitName() == null || request.getUnitName().isBlank()
                                ? root.getUnitName()
                                : request.getUnitName().trim())
                        .minStock(resolveMinStock(request.getMinStock()))
                        .hasStock(request.getHasStock() == null || request.getHasStock())
                        .code(codes.get(i))
                        .name(request.getName().trim())
                        .description(request.getDescription())
                        .salePrice(request.getSalePrice())
                        .costPrice(request.getCostPrice())
                        .imageUrl(resolveImageUrl(root.getShop().getId(), request.getImageUrl()))
                        .build();
                variants.add(variant);
                values.add(selectValues(attributes, request.getAttributeValues()));
            }

            for (int i = 0; i < variants.size(); i++) {
                Product variant = save(productRepository, variants.get(i));
                variants.set(i, variant);
                saveLinks(productAttributeLinkRepository, variant.getId(), values.get(i));
            }
            return variants;
        }

        public static List<ProductAttributeValue> selectValues(
                Map<String, Map<String, ProductAttributeValue>> attributes,
                List<ProductAttributeSelectionRequest> selections) {
            Map<String, ProductAttributeValue> selected = new LinkedHashMap<>();
            for (ProductAttributeSelectionRequest selection : orEmpty(selections)) {
                String name = selection.getName().trim();
                ProductAttributeValue value = attributes.getOrDefault(name, Map.of()).get(selection.getValue().trim());
                if (value == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.PRODUCT_ATTRIBUTE_SELECTION_INVALID);
                }
                if (selected.put(name, value) != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_DUPLICATED);
                }
            }
            return List.copyOf(selected.values());
        }

        public static List<String> resolveCodes(ProductRepository productRepository, CodeService codeService,
                UUID shopId, List<String> rawCodes) {
            List<String> codes = rawCodes.stream().map(code -> code == null ? "" : code.trim()).toList();
            List<String> manualCodes = codes.stream().filter(code -> !code.isEmpty()).toList();
            Set<String> uniqueCodes = new HashSet<>(manualCodes);
            if (uniqueCodes.size() != manualCodes.size()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_CODE_DUPLICATED);
            }
            if (!uniqueCodes.isEmpty() && productRepository.existsByShopIdAndCodeIn(shopId, uniqueCodes)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_CODE_EXISTS);
            }

            int missing = codes.size() - manualCodes.size();
            if (missing == 0) {
                return codes;
            }

            int reserved = (int) uniqueCodes.stream().filter(code -> code.startsWith(CODE_PREFIX)).count();
            Iterator<String> generatedCodes = codeService
                    .generate(Product.class, shopId, CODE_PREFIX, missing + reserved)
                    .stream()
                    .filter(code -> !uniqueCodes.contains(code))
                    .iterator();
            return codes.stream().map(code -> code.isEmpty() ? generatedCodes.next() : code).toList();
        }

        public static <T> List<T> orEmpty(List<T> items) {
            return items == null ? List.of() : items;
        }

        public static String resolveImageUrl(UUID shopId, String rawImageUrl) {
            if (rawImageUrl == null || rawImageUrl.isBlank()) {
                return null;
            }
            String imageUrl = rawImageUrl.trim();
            if (!imageUrl.startsWith(EStorageFolder.PRODUCT.getPath() + shopId + "/")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_INVALID_IMAGE);
            }
            return imageUrl;
        }

        public static ProductCategory resolveCategory(ProductCategoryRepository productCategoryRepository,
                UUID shopId, UUID categoryId) {
            if (categoryId == null) {
                return null;
            }
            return productCategoryRepository.findByIdAndShopId(categoryId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_CATEGORY_NOT_FOUND));
        }

        public static List<ProductAttributeValue> resolveValues(
                ProductAttributeValueRepository productAttributeValueRepository, UUID rootId, List<UUID> valueIds) {
            if (valueIds == null || valueIds.isEmpty()) {
                return List.of();
            }
            Set<UUID> ids = new LinkedHashSet<>(valueIds);
            List<ProductAttributeValue> values = productAttributeValueRepository.findByIds(ids);
            if (values.size() != ids.size()
                    || values.stream().anyMatch(value -> !value.getAttribute().getProduct().getId().equals(rootId))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_INVALID);
            }
            if (values.stream().map(value -> value.getAttribute().getId()).distinct().count() != values.size()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_DUPLICATED);
            }
            return values;
        }

        public static void saveLinks(ProductAttributeLinkRepository productAttributeLinkRepository, UUID productId,
                List<ProductAttributeValue> values) {
            Map<UUID, UUID> selected = new HashMap<>();
            for (ProductAttributeValue value : values) {
                selected.put(value.getAttribute().getId(), value.getId());
            }

            List<ProductAttributeLink> removed = new ArrayList<>();
            for (ProductAttributeLink link : productAttributeLinkRepository.findByIdProductIdIn(List.of(productId))) {
                UUID valueId = selected.remove(link.getId().getAttributeId());
                if (valueId == null) {
                    removed.add(link);
                } else {
                    link.setValueId(valueId);
                }
            }

            productAttributeLinkRepository.deleteAll(removed);
            productAttributeLinkRepository.saveAll(selected.entrySet().stream()
                    .map(entry -> new ProductAttributeLink(
                            new ProductAttributeLinkId(productId, entry.getKey()), entry.getValue()))
                    .toList());
        }

        public static List<ProductAttributeValue> getValues(
                ProductAttributeValueRepository productAttributeValueRepository,
                ProductAttributeLinkRepository productAttributeLinkRepository, UUID productId) {
            List<UUID> ids = getValueIds(productAttributeLinkRepository, List.of(productId)).getOrDefault(productId,
                    List.of());
            return ids.isEmpty() ? List.of() : productAttributeValueRepository.findByIds(ids);
        }

        public static Map<UUID, List<UUID>> getValueIds(
                ProductAttributeLinkRepository productAttributeLinkRepository,
                Collection<UUID> productIds) {
            if (productIds.isEmpty()) {
                return Map.of();
            }
            return productAttributeLinkRepository.findByIdProductIdIn(productIds).stream()
                    .collect(Collectors.groupingBy(link -> link.getId().getProductId(),
                            Collectors.mapping(ProductAttributeLink::getValueId, Collectors.toList())));
        }

        public static ProductResponse toResponse(ProductAttributeLinkRepository productAttributeLinkRepository,
                StockRepository stockRepository, ProductMapper productMapper, Product product) {
            return toResponses(productAttributeLinkRepository, stockRepository, productMapper, List.of(product)).getFirst();
        }

        public static List<ProductResponse> toResponses(
                ProductAttributeLinkRepository productAttributeLinkRepository, StockRepository stockRepository,
                ProductMapper productMapper, List<Product> products) {
            List<UUID> ids = products.stream().map(Product::getId).toList();
            Map<UUID, List<UUID>> valueIds = getValueIds(productAttributeLinkRepository, ids);
            Map<UUID, BigDecimal> stocks = StockServiceExtension.getCurrentStocks(stockRepository, ids);
            return products.stream()
                    .map(product -> productMapper.toResponse(product,
                            valueIds.getOrDefault(product.getId(), List.of()),
                            stocks.getOrDefault(product.getId(), BigDecimal.ZERO)))
                    .toList();
        }

        public static List<UUID> toIds(List<ProductAttributeValue> values) {
            return values.stream().map(ProductAttributeValue::getId).toList();
        }

        public static UUID getRootId(Product product) {
            return product.getParent() != null ? product.getParent().getId() : product.getId();
        }

        public static String toHistoryInfo(Product product, List<ProductAttributeValue> values) {
            return String.join("\n",
                    "Mã sản phẩm: " + product.getCode(),
                    "Tên sản phẩm: " + product.getName(),
                    "Sản phẩm gốc: " + (product.getParent() == null ? "" : product.getParent().getName()),
                    "Mô tả: " + (product.getDescription() == null ? "" : product.getDescription()),
                    "Giá bán: " + Money.format(product.getSalePrice()),
                    "Giá nhập: " + Money.format(product.getCostPrice()),
                    "Danh mục: " + (product.getProductCategory() == null ? "" : product.getProductCategory().getName()),
                    "Nhà phân phối: " + (product.getSupplier() == null ? "" : product.getSupplier().getName()),
                    "Đơn vị: " + product.getUnitName(),
                    "Theo dõi tồn: " + (product.getHasStock() ? "có" : "không"),
                    "Ngưỡng sắp hết: " + Money.formatQuantity(product.getMinStock()),
                    "Thuộc tính: " + values.stream()
                            .map(value -> value.getAttribute().getName() + " - " + value.getValue())
                            .collect(Collectors.joining(", ")));
        }
    }
}
