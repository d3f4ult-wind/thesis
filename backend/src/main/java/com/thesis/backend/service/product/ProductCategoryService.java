package com.thesis.backend.service.product;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.thesis.backend.dto.product.request.ProductCategoryRequest;
import com.thesis.backend.dto.product.response.ProductCategoryResponse;
import com.thesis.backend.entity.product.ProductCategory;
import com.thesis.backend.entity.shop.Shop;
import com.thesis.backend.mapper.product.ProductMapper;
import com.thesis.backend.repository.product.ProductCategoryRepository;
import com.thesis.backend.repository.shop.ShopRepository;
import com.thesis.backend.service.shop.ShopService.ShopServiceExtension;
import com.thesis.backend.shared.constant.ErrorMessage;
import com.thesis.backend.shared.controller.UserHeader;

import lombok.RequiredArgsConstructor;

/** DANH MỤC sản phẩm do quán tự đặt: gạch ốp lát, điện nước, lọc nước... Còn sản phẩm thì không xoá được danh mục. */
@Service
@RequiredArgsConstructor
public class ProductCategoryService {
    private final ProductCategoryRepository _productCategoryRepository;
    private final ProductMapper _productMapper;
    private final ShopRepository _shopRepository;

    @Transactional(readOnly = true)
    public List<ProductCategoryResponse> getAll(UserHeader user, UUID shopId) {
        ShopServiceExtension.getWorkingShop(_shopRepository, user, shopId);

        return _productMapper.toCategoryResponses(_productCategoryRepository.findByShopIdOrderByName(shopId));
    }

    @Transactional
    public ProductCategoryResponse create(UserHeader user, UUID shopId, ProductCategoryRequest request) {
        Shop shop = ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        return _productMapper.toCategoryResponse(ProductCategoryServiceExtension.save(_productCategoryRepository,
                ProductCategory.builder()
                        .shop(shop)
                        .name(request.getName().trim())
                        .build()));
    }

    @Transactional
    public ProductCategoryResponse update(UserHeader user, UUID shopId, UUID categoryId,
            ProductCategoryRequest request) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);

        ProductCategory category = ProductCategoryServiceExtension.getCategory(_productCategoryRepository, shopId,
                categoryId);
        category.setName(request.getName().trim());

        return _productMapper.toCategoryResponse(
                ProductCategoryServiceExtension.save(_productCategoryRepository, category));
    }

    @Transactional
    public boolean delete(UserHeader user, UUID shopId, UUID categoryId) {
        ShopServiceExtension.getManagedShop(_shopRepository, user, shopId);
        ProductCategoryServiceExtension.getCategory(_productCategoryRepository, shopId, categoryId);

        try {
            _productCategoryRepository.deleteDirectly(categoryId);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_CATEGORY_IN_USE);
        }

        return true;
    }

    public static class ProductCategoryServiceExtension {
        private ProductCategoryServiceExtension() {
        }

        /** Lưu và đổi lỗi trùng tên của database thành câu báo dễ hiểu. "Gạch" và "gạch" tính là trùng. */
        public static ProductCategory save(ProductCategoryRepository productCategoryRepository,
                ProductCategory category) {
            try {
                return productCategoryRepository.saveAndFlush(category);
            } catch (DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, ErrorMessage.PRODUCT_CATEGORY_NAME_EXISTS);
            }
        }

        public static ProductCategory getCategory(ProductCategoryRepository productCategoryRepository, UUID shopId,
                UUID categoryId) {
            return productCategoryRepository.findByIdAndShopId(categoryId, shopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            ErrorMessage.PRODUCT_CATEGORY_NOT_FOUND));
        }
    }
}
