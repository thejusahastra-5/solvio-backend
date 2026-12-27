package com.solvio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.solvio.entity.Category;
import com.solvio.service.AdminAuditService;
import com.solvio.service.CategoryService;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final AdminAuditService auditService;

    public CategoryController(CategoryService categoryService, AdminAuditService auditService) {
        this.categoryService = categoryService;
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<Category> createCategory(
            @RequestBody Category category,
            Authentication authentication) {

        Category savedCategory = categoryService.createCategory(category);
        if (authentication != null) {
            auditService.record(
                    authentication.getName(),
                    "CATEGORY_CREATED",
                    "CATEGORY",
                    savedCategory.getCategoryId(),
                    "Created category: " + savedCategory.getCategoryName()
            );
        }
        return new ResponseEntity<>(savedCategory, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<Category>> getAllCategories() {
        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Category> getCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(categoryService.getCategoryById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Category> updateCategory(
            @PathVariable Long id,
            @RequestBody Category category,
            Authentication authentication) {

        Category updatedCategory = categoryService.updateCategory(id, category);
        if (authentication != null) {
            auditService.record(
                    authentication.getName(),
                    "CATEGORY_UPDATED",
                    "CATEGORY",
                    updatedCategory.getCategoryId(),
                    "Updated category: " + updatedCategory.getCategoryName()
            );
        }
        return ResponseEntity.ok(updatedCategory);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCategory(
            @PathVariable Long id,
            Authentication authentication) {

        Category existing = categoryService.getCategoryById(id);
        categoryService.deleteCategory(id);
        if (authentication != null) {
            auditService.record(
                    authentication.getName(),
                    "CATEGORY_DELETED",
                    "CATEGORY",
                    id,
                    "Deleted category: " + existing.getCategoryName()
            );
        }
        return ResponseEntity.ok("Category deleted successfully");
    }
}
