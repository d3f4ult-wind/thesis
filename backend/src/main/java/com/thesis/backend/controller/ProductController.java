package com.thesis.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.thesis.backend.dto.product.request.ProductAttributeCreateRequest;
import com.thesis.backend.dto.product.request.ProductAttributeUpdateRequest;
import com.thesis.backend.dto.product.request.ProductAttributeValueRequest;
import com.thesis.backend.dto.product.request.ProductCategoryRequest;
import com.thesis.backend.dto.product.request.ProductCreateRequest;
import com.thesis.backend.dto.product.request.ProductDeleteRequest;
import com.thesis.backend.dto.product.request.ProductStockStatusRequest;
import com.thesis.backend.dto.product.request.ProductUnitCreateRequest;
import com.thesis.backend.dto.product.request.ProductUnitUpdateRequest;
import com.thesis.backend.dto.product.request.ProductUpdateRequest;
import com.thesis.backend.dto.product.response.ProductAttributeResponse;
import com.thesis.backend.dto.product.response.ProductAttributeValueResponse;
import com.thesis.backend.dto.product.response.ProductCategoryResponse;
import com.thesis.backend.dto.product.response.ProductDetailResponse;
import com.thesis.backend.dto.product.response.ProductImageResponse;
import com.thesis.backend.dto.product.response.ProductResponse;
import com.thesis.backend.dto.product.response.ProductUnitResponse;
import com.thesis.backend.service.product.ProductAttributeService;
import com.thesis.backend.service.product.ProductCategoryService;
import com.thesis.backend.service.product.ProductService;
import com.thesis.backend.service.product.ProductUnitService;
import com.thesis.backend.shared.controller.BaseController;
import com.thesis.backend.shared.filter.PagedResponse;
import com.thesis.backend.shared.filter.TableFilterRequest;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController extends BaseController {
    private final ProductService _productService;
    private final ProductCategoryService _productCategoryService;
    private final ProductAttributeService _productAttributeService;
    private final ProductUnitService _productUnitService;

    @PostMapping("/search")
    public ResponseEntity<PagedResponse<ProductResponse>> search(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody TableFilterRequest request) {
        return ResponseEntity.ok(_productService.search(getUserHeader(), shopId, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDetailResponse> get(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productService.get(getUserHeader(), shopId, id));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductCreateRequest request) {
        return ResponseEntity.ok(_productService.create(getUserHeader(), shopId, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductUpdateRequest request) {
        return ResponseEntity.ok(_productService.update(getUserHeader(), shopId, id, request));
    }

    @PatchMapping("/{id}/stock-status")
    public ResponseEntity<ProductResponse> updateStockStatus(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductStockStatusRequest request) {
        return ResponseEntity.ok(_productService.updateStockStatus(getUserHeader(), shopId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Boolean> delete(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productService.delete(getUserHeader(), shopId, id));
    }

    @PostMapping("/delete")
    public ResponseEntity<Boolean> deleteAll(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductDeleteRequest request) {
        return ResponseEntity.ok(_productService.deleteAll(getUserHeader(), shopId, request));
    }

    @PostMapping(path = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ProductImageResponse> uploadImage(
            @RequestParam("shop_id") UUID shopId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(_productService.uploadImage(getUserHeader(), shopId, file));
    }

    @GetMapping("/category")
    public ResponseEntity<List<ProductCategoryResponse>> getCategories(
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productCategoryService.getAll(getUserHeader(), shopId));
    }

    @PostMapping("/category")
    public ResponseEntity<ProductCategoryResponse> createCategory(
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductCategoryRequest request) {
        return ResponseEntity.ok(_productCategoryService.create(getUserHeader(), shopId, request));
    }

    @PutMapping("/category/{categoryId}")
    public ResponseEntity<ProductCategoryResponse> updateCategory(
            @PathVariable UUID categoryId,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductCategoryRequest request) {
        return ResponseEntity.ok(_productCategoryService.update(getUserHeader(), shopId, categoryId, request));
    }

    @DeleteMapping("/category/{categoryId}")
    public ResponseEntity<Boolean> deleteCategory(
            @PathVariable UUID categoryId,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productCategoryService.delete(getUserHeader(), shopId, categoryId));
    }

    @PostMapping("/{id}/attribute")
    public ResponseEntity<ProductAttributeResponse> createAttribute(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductAttributeCreateRequest request) {
        return ResponseEntity.ok(_productAttributeService.create(getUserHeader(), shopId, id, request));
    }

    @PutMapping("/{id}/attribute/{attributeId}")
    public ResponseEntity<Boolean> updateAttribute(
            @PathVariable UUID id,
            @PathVariable UUID attributeId,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductAttributeUpdateRequest request) {
        return ResponseEntity.ok(_productAttributeService.update(getUserHeader(), shopId, id, attributeId, request));
    }

    @DeleteMapping("/{id}/attribute/{attributeId}")
    public ResponseEntity<Boolean> deleteAttribute(
            @PathVariable UUID id,
            @PathVariable UUID attributeId,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productAttributeService.delete(getUserHeader(), shopId, id, attributeId));
    }

    @PostMapping("/{id}/attribute/{attributeId}/value")
    public ResponseEntity<ProductAttributeValueResponse> createAttributeValue(
            @PathVariable UUID id,
            @PathVariable UUID attributeId,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductAttributeValueRequest request) {
        return ResponseEntity.ok(_productAttributeService.createValue(getUserHeader(), shopId, id, attributeId, request));
    }

    @PutMapping("/{id}/attribute/{attributeId}/value/{valueId}")
    public ResponseEntity<ProductAttributeValueResponse> updateAttributeValue(
            @PathVariable UUID id,
            @PathVariable UUID attributeId,
            @PathVariable UUID valueId,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductAttributeValueRequest request) {
        return ResponseEntity.ok(_productAttributeService.updateValue(getUserHeader(), shopId, id, attributeId, valueId, request));
    }

    @DeleteMapping("/{id}/attribute/{attributeId}/value/{valueId}")
    public ResponseEntity<Boolean> deleteAttributeValue(
            @PathVariable UUID id,
            @PathVariable UUID attributeId,
            @PathVariable UUID valueId,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productAttributeService.deleteValue(getUserHeader(), shopId, id, attributeId, valueId));
    }

    @PostMapping("/{id}/unit")
    public ResponseEntity<ProductUnitResponse> createUnit(
            @PathVariable UUID id,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductUnitCreateRequest request) {
        return ResponseEntity.ok(_productUnitService.create(getUserHeader(), shopId, id, request));
    }

    @PutMapping("/{id}/unit/{unitId}")
    public ResponseEntity<ProductUnitResponse> updateUnit(
            @PathVariable UUID id,
            @PathVariable UUID unitId,
            @RequestParam("shop_id") UUID shopId,
            @Valid @RequestBody ProductUnitUpdateRequest request) {
        return ResponseEntity.ok(_productUnitService.update(getUserHeader(), shopId, id, unitId, request));
    }

    @DeleteMapping("/{id}/unit/{unitId}")
    public ResponseEntity<Boolean> deleteUnit(
            @PathVariable UUID id,
            @PathVariable UUID unitId,
            @RequestParam("shop_id") UUID shopId) {
        return ResponseEntity.ok(_productUnitService.delete(getUserHeader(), shopId, id, unitId));
    }
}
