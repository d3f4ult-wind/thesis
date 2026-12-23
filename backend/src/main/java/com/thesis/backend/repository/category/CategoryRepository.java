package com.thesis.backend.repository.category;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.category.Category;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
}
