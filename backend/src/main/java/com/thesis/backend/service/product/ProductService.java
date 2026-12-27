package com.thesis.backend.service.product;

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

import com.thesis.backend.dto.product.request.ProductAttributeCreateRequest;
import com.thesis.backend.dto.product.request.ProductAttributeSelectionRequest;
import com.thesis.backend.dto.product.request.ProductCreateRequest;
import com.thesis.backend.dto.product.request.ProductDeleteRequest;
import com.thesis.backend.dto.product.request.ProductSubUnitRequest;
import com.thesis.backend.dto.product.request.ProductUnitTreeRequest;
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
import com.thesis.backend.entity.product.ProductUnit;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.product.ProductMapper;
import com.thesis.backend.repository.account.AccountRepository;
import com.thesis.backend.repository.product.ProductAttributeLinkRepository;
import com.thesis.backend.repository.product.ProductAttributeRepository;
import com.thesis.backend.repository.product.ProductAttributeValueRepository;
import com.thesis.backend.repository.product.ProductCategoryRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.product.ProductUnitRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.repository.stock.StockRepository;
import com.thesis.backend.service.code.CodeService;
import com.thesis.backend.service.history.ActionHistoryService.ActionHistoryServiceExtension;
import com.thesis.backend.service.history.ActionHistoryService;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.service.stock.StockService.StockServiceExtension;
import com.thesis.backend.service.storage.ImageService;
import com.thesis.backend.shared.constant.ActionMessage;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;
import com.thesis.backend.shared.enums.ERole;
import com.thesis.backend.shared.enums.EStorageFolder;
import com.thesis.backend.shared.enums.ETypeReference;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.SpecificationBuilder;
import com.thesis.backend.shared.filter.TableFilterRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {
    private static final String CODE_PREFIX = "SP";

    private final ProductRepository _productRepository;
    private final ProductCategoryRepository _productCategoryRepository;
    private final ProductAttributeRepository _productAttributeRepository;
    private final ProductAttributeValueRepository _productAttributeValueRepository;
    private final ProductAttributeLinkRepository _productAttributeLinkRepository;
    private final ProductUnitRepository _productUnitRepository;
    private final ProductMapper _productMapper;
    private final ShopRepository _shopRepository;
    private final StockRepository _stockRepository;
    private final AccountRepository _accountRepository;
    private final CodeService _codeService;
    private final ImageService _imageService;
    private final ActionHistoryService _actionHistoryService;

    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> search(UserHeader user, UUID shopId, TableFilterRequest request) {
        ShopServiceExtension.getShopByRoles(_shopRepository, user, shopId, ERole.MANAGE, ERole.SALE);

        Specification<Product> filter = SpecificationBuilder.build(request, ProductFilterConfig.CONFIG);
        Specification<Product> specification = filter
                .and((root, query, cb) -> cb.equal(root.get("shop").get("id"), shopId));
        Pageable pageable = SpecificationBuilder.toPageable(request, ProductFilterConfig.CONFIG);
        Page<Product> page = _productRepository.findAll(specification, pageable);
        return PagedResponse.of(page,
                products -> ProductServiceExtension.toResponses(_productAttributeLinkRepository, _stockRepository, _productMapper,
                        products));
    }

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
                .units(_productMapper.toUnitResponses(_productUnitRepository.findByProductIdOrderByCreatedAt(rootId)))
                .variants(ProductServiceExtension.toResponses(_productAttributeLinkRepository, _stockRepository, _productMapper,
                        _productRepository.findByParentIdOrderByCreatedAt(productId)))
                .build();
    }

    @Transactional
    public ProductResponse create(UserHeader user, UUID shopId, ProductCreateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Product parent = request.getParentId() == null
                ? null
                : ProductServiceExtension.getProduct(_productRepository, shopId, request.getParentId());
        if (parent != null && parent.getParent() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_INVALID_PARENT);
        }

        List<ProductVariantCreateRequest> variantRequests = ProductServiceExtension.orEmpty(request.getVariants());
        if (parent != null && (request.getUnit() != null
                || !variantRequests.isEmpty()
                || !ProductServiceExtension.orEmpty(request.getAttributes()).isEmpty()
                || !ProductServiceExtension.orEmpty(request.getAttributeValues()).isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_VARIANT_NESTED);
        }

        List<String> rawCodes = new ArrayList<>();
        rawCodes.add(request.getCode());
        variantRequests.forEach(variant -> rawCodes.add(variant.getCode()));
        List<String> codes = ProductServiceExtension.resolveCodes(_productRepository, _codeService, shopId, rawCodes);

        Product product = Product.builder()
                .shop(shop)
                .parent(parent)
                .name(request.getName().trim())
                .description(request.getDescription())
                .salePrice(request.getSalePrice())
                .costPrice(request.getCostPrice())
                .imageUrl(ProductServiceExtension.resolveImageUrl(shopId, request.getImageUrl()))
                .productCategory(parent != null
                        ? parent.getProductCategory()
                        : ProductServiceExtension.resolveCategory(_productCategoryRepository, shopId,
                                request.getProductCategoryId()))
                .unit(ProductServiceExtension.resolveUnit(_productUnitRepository, parent, null, request.getUnitId()))
                .code(codes.getFirst())
                .build();
        ProductServiceExtension.setStockConfig(product, request.getHasStock(), request.getValidateStock(),
                request.getMinStock(), request.getMaxStock());
        List<ProductAttributeValue> values = ProductServiceExtension.resolveValues(_productAttributeValueRepository,
                parent == null ? null : parent.getId(),
                request.getAttributeValueIds());

        product = ProductServiceExtension.save(_productRepository, product);

        List<Product> variants = List.of();
        if (parent == null) {
            Map<String, Map<String, ProductAttributeValue>> attributes = ProductServiceExtension.createAttributes(
                    _productAttributeRepository, _productAttributeValueRepository, product,
                    ProductServiceExtension.orEmpty(request.getAttributes()));
            Map<String, ProductUnit> units = ProductServiceExtension.createUnits(_productUnitRepository, product,
                    request.getUnit());
            product.setUnit(ProductServiceExtension.selectUnit(units, request.getUnitName()));
            values = ProductServiceExtension.selectValues(attributes, request.getAttributeValues());
            variants = ProductServiceExtension.createVariants(_productRepository, _productAttributeLinkRepository,
                    product, variantRequests, codes.subList(1, codes.size()), attributes, units);
        }
        ProductServiceExtension.saveLinks(_productAttributeLinkRepository, product.getId(), values);

        String info = ProductServiceExtension.toHistoryInfo(product, values);
        if (!variants.isEmpty()) {
            info += "\nBiến thể: " + variants.stream()
                    .map(variant -> variant.getName() + " (" + variant.getCode() + ")")
                    .collect(Collectors.joining(", "));
        }
        _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, ActionMessage.CREATE, info);

        StockServiceExtension.createInitial(_stockRepository, _accountRepository, _actionHistoryService, user, product,
                request.getStock());
        for (int i = 0; i < variants.size(); i++) {
            StockServiceExtension.createInitial(_stockRepository, _accountRepository, _actionHistoryService, user,
                    variants.get(i), variantRequests.get(i).getStock());
        }

        return _productMapper.toResponse(product, ProductServiceExtension.toIds(values),
                request.getStock() == null ? 0L : request.getStock());
    }

    @Transactional
    public ProductResponse update(UserHeader user, UUID shopId, UUID productId, ProductUpdateRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Product product = ProductServiceExtension.getProduct(_productRepository, shopId, productId);
        String oldInfo = ProductServiceExtension.toHistoryInfo(product,
                ProductServiceExtension.getValues(_productAttributeValueRepository, _productAttributeLinkRepository,
                        productId));

        String code = request.getCode() == null ? "" : request.getCode().trim();
        if (!code.isEmpty() && !code.equals(product.getCode())) {
            product.setCode(ProductServiceExtension.resolveCodes(_productRepository, _codeService, shopId,
                    List.of(code)).getFirst());
        }

        ProductCategory category = product.getParent() != null
                ? product.getParent().getProductCategory()
                : ProductServiceExtension.resolveCategory(_productCategoryRepository, shopId,
                        request.getProductCategoryId());
        ProductUnit unit = ProductServiceExtension.resolveUnit(_productUnitRepository, product.getParent(), product,
                request.getUnitId());
        List<ProductAttributeValue> values = ProductServiceExtension.resolveValues(_productAttributeValueRepository,
                ProductServiceExtension.getRootId(product), request.getAttributeValueIds());

        _productMapper.update(request, product);
        product.setImageUrl(ProductServiceExtension.resolveImageUrl(shopId, request.getImageUrl()));
        product.setProductCategory(category);
        product.setUnit(unit);
        ProductServiceExtension.setStockConfig(product, request.getHasStock(), request.getValidateStock(),
                request.getMinStock() == null ? product.getMinStock() : request.getMinStock().orElse(null),
                request.getMaxStock() == null ? product.getMaxStock() : request.getMaxStock().orElse(null));
        for (Product variant : _productRepository.findByParentIdOrderByCreatedAt(productId)) {
            variant.setProductCategory(category);
        }

        product = ProductServiceExtension.save(_productRepository, product);
        ProductServiceExtension.saveLinks(_productAttributeLinkRepository, productId, values);

        String newInfo = ProductServiceExtension.toHistoryInfo(product, values);
        if (!oldInfo.equals(newInfo)) {
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo, newInfo));
        }

        return _productMapper.toResponse(product, ProductServiceExtension.toIds(values),
                StockServiceExtension.getCurrentStock(_stockRepository, productId));
    }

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
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, ActionMessage.UPDATE,
                    ActionHistoryServiceExtension.toUpdateDetail(oldInfo,
                            ProductServiceExtension.toHistoryInfo(product, values)));
        }

        return _productMapper.toResponse(product, ProductServiceExtension.toIds(values),
                StockServiceExtension.getCurrentStock(_stockRepository, productId));
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID productId) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Product product = ProductServiceExtension.getProduct(_productRepository, shopId, productId);
        if (_productRepository.existsByParentId(productId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_HAS_VARIANTS);
        }

        _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, ActionMessage.DELETE,
                ProductServiceExtension.toHistoryInfo(product,
                        ProductServiceExtension.getValues(_productAttributeValueRepository,
                                _productAttributeLinkRepository, productId)));

        try {
            _productRepository.deleteDirectly(productId);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_HAS_VARIANTS);
        }

        return true;
    }

    @Transactional
    public boolean deleteAll(UserHeader user, UUID shopId, ProductDeleteRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        Set<UUID> ids = request.getIds();
        List<Product> products = _productRepository.findByIdInAndShopId(ids, shopId);
        if (products.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ErrorMessage.PRODUCT_NOT_FOUND);
        }
        if (_productRepository.existsByParentIdInAndIdNotIn(ids, ids)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_DELETE_MISSING_VARIANTS);
        }

        Map<UUID, List<ProductAttributeValue>> values = ProductServiceExtension.getValuesByProduct(
                _productAttributeValueRepository, _productAttributeLinkRepository, ids);
        for (Product product : products) {
            _actionHistoryService.create(user, shop, ETypeReference.PRODUCT, ActionMessage.DELETE,
                    ProductServiceExtension.toHistoryInfo(product, values.getOrDefault(product.getId(), List.of())));
        }

        try {
            _productRepository.deleteAllDirectly(ids);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_DELETE_MISSING_VARIANTS);
        }

        return true;
    }

    public ProductImageResponse uploadImage(UserHeader user, UUID shopId, MultipartFile file) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return new ProductImageResponse(_imageService.upload(EStorageFolder.PRODUCT, shopId.toString(), file));
    }

    public static class ProductServiceExtension {
        private ProductServiceExtension() {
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

        public static Map<String, ProductUnit> createUnits(ProductUnitRepository productUnitRepository,
                Product product, ProductUnitTreeRequest request) {
            Map<String, ProductUnit> units = new HashMap<>();
            if (request == null) {
                return units;
            }

            ProductUnit root = productUnitRepository.save(ProductUnit.builder()
                    .shop(product.getShop())
                    .product(product)
                    .name(request.getName().trim())
                    .build());
            units.put(root.getName(), root);

            for (ProductSubUnitRequest subUnit : orEmpty(request.getSubUnits())) {
                ProductUnit unit = productUnitRepository.save(ProductUnit.builder()
                        .shop(product.getShop())
                        .product(product)
                        .parent(root)
                        .name(subUnit.getName().trim())
                        .conversionRate(subUnit.getConversionRate())
                        .build());
                if (units.put(unit.getName(), unit) != null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_UNIT_DUPLICATED);
                }
            }
            return units;
        }

        public static List<Product> createVariants(ProductRepository productRepository,
                ProductAttributeLinkRepository productAttributeLinkRepository, Product root,
                List<ProductVariantCreateRequest> requests, List<String> codes,
                Map<String, Map<String, ProductAttributeValue>> attributes, Map<String, ProductUnit> units) {
            List<Product> variants = new ArrayList<>();
            List<List<ProductAttributeValue>> values = new ArrayList<>();
            for (int i = 0; i < requests.size(); i++) {
                ProductVariantCreateRequest request = requests.get(i);
                Product variant = Product.builder()
                        .shop(root.getShop())
                        .parent(root)
                        .productCategory(root.getProductCategory())
                        .unit(selectUnit(units, request.getUnitName()))
                        .code(codes.get(i))
                        .name(request.getName().trim())
                        .description(request.getDescription())
                        .salePrice(request.getSalePrice())
                        .costPrice(request.getCostPrice())
                        .imageUrl(resolveImageUrl(root.getShop().getId(), request.getImageUrl()))
                        .build();
                setStockConfig(variant, request.getHasStock(), request.getValidateStock(), request.getMinStock(),
                        request.getMaxStock());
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

        public static void setStockConfig(Product product, Boolean hasStock, Boolean validateStock, Long minStock,
                Long maxStock) {
            if (minStock != null && maxStock != null && minStock > maxStock) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.STOCK_INVALID_LIMIT);
            }
            if (hasStock != null) {
                product.setHasStock(hasStock);
            }
            if (validateStock != null) {
                product.setValidateStock(validateStock);
            }
            product.setMinStock(minStock);
            product.setMaxStock(maxStock);
        }

        public static ProductUnit selectUnit(Map<String, ProductUnit> units, String name) {
            if (name == null || name.isBlank()) {
                return null;
            }
            ProductUnit unit = units.get(name.trim());
            if (unit == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_UNIT_INVALID);
            }
            return unit;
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

        public static ProductUnit resolveUnit(ProductUnitRepository productUnitRepository, Product parent,
                Product product, UUID unitId) {
            if (unitId == null) {
                return null;
            }
            Product root = parent != null ? parent : product;
            ProductUnit unit = root == null ? null
                    : productUnitRepository.findByIdAndProductId(unitId, root.getId()).orElse(null);
            if (unit == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_UNIT_INVALID);
            }
            return unit;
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

        public static Map<UUID, List<ProductAttributeValue>> getValuesByProduct(
                ProductAttributeValueRepository productAttributeValueRepository,
                ProductAttributeLinkRepository productAttributeLinkRepository, Collection<UUID> productIds) {
            Map<UUID, List<UUID>> valueIds = getValueIds(productAttributeLinkRepository, productIds);
            if (valueIds.isEmpty()) {
                return Map.of();
            }
            Map<UUID, ProductAttributeValue> values = productAttributeValueRepository
                    .findByIds(valueIds.values().stream().flatMap(List::stream).collect(Collectors.toSet())).stream()
                    .collect(Collectors.toMap(ProductAttributeValue::getId, value -> value));
            return valueIds.entrySet().stream()
                    .collect(Collectors.toMap(Map.Entry::getKey,
                            entry -> entry.getValue().stream().map(values::get).toList()));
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
            Map<UUID, Long> stocks = StockServiceExtension.getCurrentStocks(stockRepository, ids);
            return products.stream()
                    .map(product -> productMapper.toResponse(product,
                            valueIds.getOrDefault(product.getId(), List.of()),
                            stocks.getOrDefault(product.getId(), 0L)))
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
                    "Giá bán: " + product.getSalePrice(),
                    "Giá gốc: " + product.getCostPrice(),
                    "Danh mục: " + (product.getProductCategory() == null ? "" : product.getProductCategory().getName()),
                    "Đơn vị: " + (product.getUnit() == null ? "" : product.getUnit().getName()),
                    "Tồn kho: " + (product.getHasStock() ? "Bật" : "Tắt"),
                    "Chặn vượt mức tồn: " + (product.getValidateStock() ? "Bật" : "Tắt"),
                    "Tồn tối thiểu: " + (product.getMinStock() == null ? "" : product.getMinStock()),
                    "Tồn tối đa: " + (product.getMaxStock() == null ? "" : product.getMaxStock()),
                    "Thuộc tính: " + values.stream()
                            .map(value -> value.getAttribute().getName() + " - " + value.getValue())
                            .collect(Collectors.joining(", ")));
        }
    }
}
