package com.thesis.backend.service.product;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.product.request.ProductAttributeCreateRequest;
import com.thesis.backend.dto.product.request.ProductAttributeUpdateRequest;
import com.thesis.backend.dto.product.request.ProductAttributeValueRequest;
import com.thesis.backend.dto.product.response.ProductAttributeResponse;
import com.thesis.backend.dto.product.response.ProductAttributeValueResponse;
import com.thesis.backend.entity.product.Product;
import com.thesis.backend.entity.product.ProductAttribute;
import com.thesis.backend.entity.product.ProductAttributeValue;
import com.thesis.backend.mapper.product.ProductMapper;
import com.thesis.backend.repository.product.ProductAttributeRepository;
import com.thesis.backend.repository.product.ProductAttributeValueRepository;
import com.thesis.backend.repository.product.ProductRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.product.ProductService.ProductServiceExtension;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;

import lombok.RequiredArgsConstructor;

/**
 * THUỘC TÍNH CỦA SẢN PHẨM, dùng cho món có nhiều loại: gạch có nhiều màu, ống có nhiều cỡ. Chỉ chủ sửa được.
 *
 * Thuộc tính chỉ gắn vào sản phẩm GỐC, các biến thể chọn giá trị trong đó. Mỗi biến thể là một sản phẩm riêng, có mã, giá
 * và tồn riêng, nên bán hàng và sổ kho không cần biết gì về thuộc tính.
 */
@Service
@RequiredArgsConstructor
public class ProductAttributeService {
    private final ProductAttributeRepository _productAttributeRepository;
    private final ProductAttributeValueRepository _productAttributeValueRepository;
    private final ProductMapper _productMapper;
    private final ProductRepository _productRepository;
    private final ShopRepository _shopRepository;

    /** Thêm một thuộc tính cho sản phẩm gốc, kèm luôn các giá trị nếu có. */
    @Transactional
    public ProductAttributeResponse create(UserHeader user, UUID shopId, UUID productId,
            ProductAttributeCreateRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        Product product = ProductServiceExtension.getRootProduct(_productRepository, shopId, productId);

        ProductAttribute attribute = _productAttributeRepository.save(ProductAttribute.builder()
                .shop(product.getShop())
                .product(product)
                .name(request.getName().trim())
                .build());

        List<ProductAttributeValue> values = new ArrayList<>();
        if (request.getValues() != null) {
            for (String value : request.getValues()) {
                values.add(ProductAttributeServiceExtension.saveValue(_productAttributeValueRepository, attribute,
                        value));
            }
        }

        return _productMapper.toAttributeResponse(attribute, values);
    }

    @Transactional
    public boolean update(UserHeader user, UUID shopId, UUID productId, UUID attributeId,
            ProductAttributeUpdateRequest request) {
        ProductAttribute attribute = ProductAttributeServiceExtension.getAttribute(_productAttributeRepository,
                _productRepository, _shopRepository, user, shopId, productId, attributeId);
        attribute.setName(request.getName().trim());
        _productAttributeRepository.save(attribute);

        return true;
    }

    /** Xoá thuộc tính. Các biến thể chỉ mất nhãn "Màu: Trắng", bản thân biến thể, giá và tồn không đổi. */
    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID productId, UUID attributeId) {
        ProductAttributeServiceExtension.getAttribute(_productAttributeRepository, _productRepository,
                _shopRepository, user, shopId, productId, attributeId);
        _productAttributeRepository.deleteDirectly(attributeId);

        return true;
    }

    @Transactional
    public ProductAttributeValueResponse createValue(UserHeader user, UUID shopId, UUID productId, UUID attributeId,
            ProductAttributeValueRequest request) {
        ProductAttribute attribute = ProductAttributeServiceExtension.getAttribute(_productAttributeRepository,
                _productRepository, _shopRepository, user, shopId, productId, attributeId);

        return _productMapper.toAttributeValueResponse(ProductAttributeServiceExtension.saveValue(
                _productAttributeValueRepository, attribute, request.getValue()));
    }

    @Transactional
    public ProductAttributeValueResponse updateValue(UserHeader user, UUID shopId, UUID productId, UUID attributeId,
            UUID valueId, ProductAttributeValueRequest request) {
        ProductAttributeServiceExtension.getAttribute(_productAttributeRepository, _productRepository,
                _shopRepository, user, shopId, productId, attributeId);

        ProductAttributeValue value = ProductAttributeServiceExtension.getValue(_productAttributeValueRepository,
                attributeId, valueId);
        value.setValue(request.getValue().trim());

        return _productMapper.toAttributeValueResponse(_productAttributeValueRepository.save(value));
    }

    @Transactional
    public boolean deleteValue(UserHeader user, UUID shopId, UUID productId, UUID attributeId, UUID valueId) {
        ProductAttributeServiceExtension.getAttribute(_productAttributeRepository, _productRepository,
                _shopRepository, user, shopId, productId, attributeId);
        ProductAttributeServiceExtension.getValue(_productAttributeValueRepository, attributeId, valueId);
        _productAttributeValueRepository.deleteDirectly(valueId);

        return true;
    }

    public static class ProductAttributeServiceExtension {
        private ProductAttributeServiceExtension() {
        }

        public static ProductAttributeValue saveValue(
                ProductAttributeValueRepository productAttributeValueRepository, ProductAttribute attribute,
                String value) {
            return productAttributeValueRepository.save(ProductAttributeValue.builder()
                    .shop(attribute.getShop())
                    .attribute(attribute)
                    .value(value.trim())
                    .build());
        }

        public static ProductAttribute getAttribute(ProductAttributeRepository productAttributeRepository,
                ProductRepository productRepository, ShopRepository shopRepository, UserHeader user, UUID shopId,
                UUID productId, UUID attributeId) {
            ShopServiceExtension.getManagedShop(shopRepository, user, shopId);
            ProductServiceExtension.getRootProduct(productRepository, shopId, productId);

            return productAttributeRepository.findByIdAndProductId(attributeId, productId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_ATTRIBUTE_NOT_FOUND));
        }

        public static ProductAttributeValue getValue(ProductAttributeValueRepository productAttributeValueRepository,
                UUID attributeId, UUID valueId) {
            return productAttributeValueRepository.findByIdAndAttributeId(valueId, attributeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_ATTRIBUTE_VALUE_NOT_FOUND));
        }
    }
}
