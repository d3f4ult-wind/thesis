package com.thesis.backend.repository.product;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thesis.backend.entity.product.ProductAttributeLink;
import com.thesis.backend.entity.product.ProductAttributeLinkId;

public interface ProductAttributeLinkRepository extends JpaRepository<ProductAttributeLink, ProductAttributeLinkId> {
    List<ProductAttributeLink> findByIdProductIdIn(Collection<UUID> productIds);

    @Query("""
            SELECT l.id.productId AS productId, a.name AS name, v.value AS value
            FROM ProductAttributeLink l
            JOIN ProductAttributeValue v ON v.id = l.valueId
            JOIN v.attribute a
            WHERE l.id.productId IN :productIds
            ORDER BY a.createdAt, a.id
            """)
    List<AttributeRow> findAttributeRows(@Param("productIds") Collection<UUID> productIds);

    interface AttributeRow {
        UUID getProductId();

        String getName();

        String getValue();
    }
}
