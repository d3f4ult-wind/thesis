package com.thesis.backend.service.product;

import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.product.request.ProductUnitCreateRequest;
import com.thesis.backend.dto.product.request.ProductUnitUpdateRequest;
import com.thesis.backend.dto.product.response.ProductUnitResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.product.ProductUnit;
import com.thesis.backend.mapper.product.ProductMapper;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.product.ProductUnitRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.product.ProductService.ProductServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductUnitService {
    private final ProductUnitRepository _productUnitRepository;
    private final ProductMapper _productMapper;
    private final ProductRepository _productRepository;
    private final ShopRepository _shopRepository;

    @Transactional
    public ProductUnitResponse create(UserHeader user, UUID shopId, UUID productId, ProductUnitCreateRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        Product product = ProductServiceExtension.getRootProduct(_productRepository, shopId, productId);

        ProductUnit parent = null;
        if (request.getParentId() != null) {
            parent = _productUnitRepository.findByIdAndProductId(request.getParentId(), productId)
                    .filter(unit -> unit.getParent() == null)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            ErrorMessage.PRODUCT_UNIT_INVALID_PARENT));
        } else if (_productUnitRepository.existsByProductIdAndParentIsNull(productId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_UNIT_ROOT_EXISTS);
        }
        ProductUnitServiceExtension.checkConversionRate(parent, request.getConversionRate());

        ProductUnit unit = ProductUnit.builder()
                .shop(product.getShop())
                .product(product)
                .parent(parent)
                .name(request.getName().trim())
                .conversionRate(request.getConversionRate())
                .build();
        try {
            unit = _productUnitRepository.saveAndFlush(unit);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_UNIT_ROOT_EXISTS);
        }

        if (parent == null) {
            product.setUnit(unit);
        }

        return _productMapper.toUnitResponse(unit);
    }

    @Transactional
    public ProductUnitResponse update(UserHeader user, UUID shopId, UUID productId, UUID unitId,
            ProductUnitUpdateRequest request) {
        ProductUnit unit = ProductUnitServiceExtension.getUnit(_productUnitRepository, _productRepository,
                _shopRepository, user, shopId, productId, unitId);
        ProductUnitServiceExtension.checkConversionRate(unit.getParent(), request.getConversionRate());

        unit.setName(request.getName().trim());
        unit.setConversionRate(request.getConversionRate());

        return _productMapper.toUnitResponse(_productUnitRepository.save(unit));
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID productId, UUID unitId) {
        ProductUnitServiceExtension.getUnit(_productUnitRepository, _productRepository, _shopRepository, user,
                shopId, productId, unitId);
        _productUnitRepository.deleteDirectly(unitId);

        return true;
    }

    public static class ProductUnitServiceExtension {
        private ProductUnitServiceExtension() {
        }

        public static ProductUnit getUnit(ProductUnitRepository productUnitRepository,
                ProductRepository productRepository, ShopRepository shopRepository, UserHeader user, UUID shopId,
                UUID productId, UUID unitId) {
            ShopServiceExtension.getManagedShop(shopRepository, user, shopId);
            ProductServiceExtension.getRootProduct(productRepository, shopId, productId);

            return productUnitRepository.findByIdAndProductId(unitId, productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_UNIT_NOT_FOUND));
        }

        public static void checkConversionRate(ProductUnit parent, Integer conversionRate) {
            if (parent == null && conversionRate != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_UNIT_ROOT_RATE);
            }
            if (parent != null && conversionRate == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ErrorMessage.PRODUCT_UNIT_INVALID_RATE);
            }
        }
    }
}
