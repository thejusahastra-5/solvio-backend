package com.solvio.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.solvio.entity.Category;
import com.solvio.repository.CategoryRepository;
import com.solvio.repository.ListingRepository;
import com.solvio.repository.ServiceRequestRepository;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final ListingRepository listingRepository;

    public CategoryService(
            CategoryRepository categoryRepository,
            ServiceRequestRepository serviceRequestRepository,
            ListingRepository listingRepository) {
        this.categoryRepository = categoryRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.listingRepository = listingRepository;
    }

    public Category createCategory(Category category) {
        if (category.getCategoryName() == null || category.getCategoryName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category name is required");
        }
        String normalizedName = category.getCategoryName().trim();
        if (categoryRepository.existsByCategoryName(normalizedName)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }
        category.setCategoryName(normalizedName);
        return categoryRepository.save(category);
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    public Category updateCategory(Long id, Category updatedCategory) {
        Category existingCategory = getCategoryById(id);
        if (updatedCategory.getCategoryName() == null || updatedCategory.getCategoryName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category name is required");
        }
        String nextName = updatedCategory.getCategoryName().trim();
        if (!existingCategory.getCategoryName().equals(nextName)
                && categoryRepository.existsByCategoryName(nextName)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }
        existingCategory.setCategoryName(nextName);
        existingCategory.setDescription(updatedCategory.getDescription());
        return categoryRepository.save(existingCategory);
    }

    public void deleteCategory(Long id) {
        Category existingCategory = getCategoryById(id);
        if (serviceRequestRepository.existsByCategoryCategoryId(id)
                || listingRepository.existsByCategory_CategoryId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete category because existing service requests or listings depend on it."
            );
        }
        categoryRepository.delete(existingCategory);
    }
}
