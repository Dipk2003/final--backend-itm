package com.itech.itech_backend.modules.employee.controller;

import com.itech.itech_backend.modules.buyer.model.Category;
import com.itech.itech_backend.modules.buyer.model.SubCategory;
import com.itech.itech_backend.modules.buyer.model.MicroCategory;
import com.itech.itech_backend.modules.buyer.service.BuyerCategoryService;
import com.itech.itech_backend.modules.shared.dto.CreateCategoryDto;
import com.itech.itech_backend.modules.shared.dto.CreateSubCategoryDto;
import com.itech.itech_backend.modules.shared.dto.CreateMicroCategoryDto;
import com.itech.itech_backend.modules.shared.dto.UpdateCategoryDto;
import com.itech.itech_backend.modules.shared.dto.UpdateSubCategoryDto;
import com.itech.itech_backend.modules.shared.dto.UpdateMicroCategoryDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employee/category-management")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('DATA_ENTRY') or hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class CategoryManagementController {

    private final BuyerCategoryService categoryService;

    // ================================
    // CATEGORY MANAGEMENT
    // ================================

    /**
     * Get all categories with pagination
     */
    @GetMapping("/categories")
    public ResponseEntity<Map<String, Object>> getAllCategories(
            Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean isActive) {
        try {
            log.info("📂 Get categories request - page: {}, size: {}, search: {}, active: {}", 
                    pageable.getPageNumber(), pageable.getPageSize(), search, isActive);

            Page<Category> categories = categoryService.getCategoriesWithFilters(pageable, search, isActive);
            
            Map<String, Object> response = createSuccessResponse("Categories retrieved successfully", categories);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting categories: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve categories: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get category by ID with sub-categories
     */
    @GetMapping("/categories/{id}")
    public ResponseEntity<Map<String, Object>> getCategoryById(@PathVariable Long id) {
        try {
            log.info("🔍 Get category by ID: {}", id);

            Category category = categoryService.getCategoryWithSubCategories(id);
            if (category == null) {
                return createErrorResponse("Category not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("Category retrieved successfully", category);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting category by ID: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Create new category
     */
    @PostMapping("/categories")
    public ResponseEntity<Map<String, Object>> createCategory(@Valid @RequestBody CreateCategoryDto categoryDto) {
        try {
            log.info("✅ Create category request: {}", categoryDto.getName());

            Category category = categoryService.createCategory(categoryDto);

            Map<String, Object> response = createSuccessResponse("Category created successfully", category);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid category data: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error creating category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to create category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update category
     */
    @PutMapping("/categories/{id}")
    public ResponseEntity<Map<String, Object>> updateCategory(
            @PathVariable Long id, 
            @Valid @RequestBody UpdateCategoryDto categoryDto) {
        try {
            log.info("🔄 Update category request: ID {}", id);

            Category category = categoryService.updateCategory(id, categoryDto);

            Map<String, Object> response = createSuccessResponse("Category updated successfully", category);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid category data or category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error updating category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Toggle category active status
     */
    @PatchMapping("/categories/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleCategoryStatus(@PathVariable Long id) {
        try {
            log.info("🔄 Toggle category status: ID {}", id);

            Category category = categoryService.toggleCategoryStatus(id);

            Map<String, Object> response = createSuccessResponse("Category status updated successfully", category);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error toggling category status: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update category status: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete category
     */
    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteCategory(@PathVariable Long id) {
        try {
            log.info("🗑️ Delete category request: ID {}", id);

            boolean deleted = categoryService.deleteCategory(id);
            if (!deleted) {
                return createErrorResponse("Cannot delete category - it may have associated sub-categories or products", HttpStatus.BAD_REQUEST);
            }

            Map<String, Object> response = createSuccessResponse("Category deleted successfully", null);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error deleting category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to delete category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // SUB-CATEGORY MANAGEMENT
    // ================================

    /**
     * Get all sub-categories by category
     */
    @GetMapping("/categories/{categoryId}/sub-categories")
    public ResponseEntity<Map<String, Object>> getSubCategoriesByCategory(
            @PathVariable Long categoryId,
            Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean isActive) {
        try {
            log.info("📂 Get sub-categories for category ID: {}", categoryId);

            Page<SubCategory> subCategories = categoryService.getSubCategoriesByCategory(categoryId, pageable, search, isActive);
            
            Map<String, Object> response = createSuccessResponse("Sub-categories retrieved successfully", subCategories);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting sub-categories: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve sub-categories: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get sub-category by ID with micro-categories
     */
    @GetMapping("/sub-categories/{id}")
    public ResponseEntity<Map<String, Object>> getSubCategoryById(@PathVariable Long id) {
        try {
            log.info("🔍 Get sub-category by ID: {}", id);

            SubCategory subCategory = categoryService.getSubCategoryWithMicroCategories(id);
            if (subCategory == null) {
                return createErrorResponse("Sub-category not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("Sub-category retrieved successfully", subCategory);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting sub-category by ID: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve sub-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Create new sub-category
     */
    @PostMapping("/categories/{categoryId}/sub-categories")
    public ResponseEntity<Map<String, Object>> createSubCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody CreateSubCategoryDto subCategoryDto) {
        try {
            log.info("✅ Create sub-category request for category {}: {}", categoryId, subCategoryDto.getName());

            SubCategory subCategory = categoryService.createSubCategory(categoryId, subCategoryDto);

            Map<String, Object> response = createSuccessResponse("Sub-category created successfully", subCategory);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid sub-category data: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error creating sub-category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to create sub-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update sub-category
     */
    @PutMapping("/sub-categories/{id}")
    public ResponseEntity<Map<String, Object>> updateSubCategory(
            @PathVariable Long id, 
            @Valid @RequestBody UpdateSubCategoryDto subCategoryDto) {
        try {
            log.info("🔄 Update sub-category request: ID {}", id);

            SubCategory subCategory = categoryService.updateSubCategory(id, subCategoryDto);

            Map<String, Object> response = createSuccessResponse("Sub-category updated successfully", subCategory);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid sub-category data or sub-category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error updating sub-category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update sub-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Toggle sub-category active status
     */
    @PatchMapping("/sub-categories/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleSubCategoryStatus(@PathVariable Long id) {
        try {
            log.info("🔄 Toggle sub-category status: ID {}", id);

            SubCategory subCategory = categoryService.toggleSubCategoryStatus(id);

            Map<String, Object> response = createSuccessResponse("Sub-category status updated successfully", subCategory);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Sub-category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error toggling sub-category status: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update sub-category status: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete sub-category
     */
    @DeleteMapping("/sub-categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteSubCategory(@PathVariable Long id) {
        try {
            log.info("🗑️ Delete sub-category request: ID {}", id);

            boolean deleted = categoryService.deleteSubCategory(id);
            if (!deleted) {
                return createErrorResponse("Cannot delete sub-category - it may have associated micro-categories or products", HttpStatus.BAD_REQUEST);
            }

            Map<String, Object> response = createSuccessResponse("Sub-category deleted successfully", null);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Sub-category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error deleting sub-category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to delete sub-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // MICRO-CATEGORY MANAGEMENT
    // ================================

    /**
     * Get all micro-categories by sub-category
     */
    @GetMapping("/sub-categories/{subCategoryId}/micro-categories")
    public ResponseEntity<Map<String, Object>> getMicroCategoriesBySubCategory(
            @PathVariable Long subCategoryId,
            Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean isActive) {
        try {
            log.info("📂 Get micro-categories for sub-category ID: {}", subCategoryId);

            Page<MicroCategory> microCategories = categoryService.getMicroCategoriesBySubCategory(subCategoryId, pageable, search, isActive);
            
            Map<String, Object> response = createSuccessResponse("Micro-categories retrieved successfully", microCategories);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting micro-categories: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve micro-categories: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get micro-category by ID
     */
    @GetMapping("/micro-categories/{id}")
    public ResponseEntity<Map<String, Object>> getMicroCategoryById(@PathVariable Long id) {
        try {
            log.info("🔍 Get micro-category by ID: {}", id);

            MicroCategory microCategory = categoryService.getMicroCategoryById(id);
            if (microCategory == null) {
                return createErrorResponse("Micro-category not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("Micro-category retrieved successfully", microCategory);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting micro-category by ID: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve micro-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Create new micro-category
     */
    @PostMapping("/sub-categories/{subCategoryId}/micro-categories")
    public ResponseEntity<Map<String, Object>> createMicroCategory(
            @PathVariable Long subCategoryId,
            @Valid @RequestBody CreateMicroCategoryDto microCategoryDto) {
        try {
            log.info("✅ Create micro-category request for sub-category {}: {}", subCategoryId, microCategoryDto.getName());

            MicroCategory microCategory = categoryService.createMicroCategory(subCategoryId, microCategoryDto);

            Map<String, Object> response = createSuccessResponse("Micro-category created successfully", microCategory);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid micro-category data: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error creating micro-category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to create micro-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update micro-category
     */
    @PutMapping("/micro-categories/{id}")
    public ResponseEntity<Map<String, Object>> updateMicroCategory(
            @PathVariable Long id, 
            @Valid @RequestBody UpdateMicroCategoryDto microCategoryDto) {
        try {
            log.info("🔄 Update micro-category request: ID {}", id);

            MicroCategory microCategory = categoryService.updateMicroCategory(id, microCategoryDto);

            Map<String, Object> response = createSuccessResponse("Micro-category updated successfully", microCategory);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid micro-category data or micro-category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error updating micro-category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update micro-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Toggle micro-category active status
     */
    @PatchMapping("/micro-categories/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleMicroCategoryStatus(@PathVariable Long id) {
        try {
            log.info("🔄 Toggle micro-category status: ID {}", id);

            MicroCategory microCategory = categoryService.toggleMicroCategoryStatus(id);

            Map<String, Object> response = createSuccessResponse("Micro-category status updated successfully", microCategory);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Micro-category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error toggling micro-category status: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update micro-category status: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete micro-category
     */
    @DeleteMapping("/micro-categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteMicroCategory(@PathVariable Long id) {
        try {
            log.info("🗑️ Delete micro-category request: ID {}", id);

            boolean deleted = categoryService.deleteMicroCategory(id);
            if (!deleted) {
                return createErrorResponse("Cannot delete micro-category - it may have associated products", HttpStatus.BAD_REQUEST);
            }

            Map<String, Object> response = createSuccessResponse("Micro-category deleted successfully", null);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Micro-category not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error deleting micro-category: {}", e.getMessage(), e);
            return createErrorResponse("Failed to delete micro-category: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // BULK OPERATIONS
    // ================================

    /**
     * Bulk import categories from Excel
     */
    @PostMapping("/categories/bulk-import")
    public ResponseEntity<Map<String, Object>> bulkImportCategories(@RequestParam("file") MultipartFile file) {
        try {
            log.info("📁 Bulk import categories from file: {}", file.getOriginalFilename());

            Map<String, Object> result = categoryService.bulkImportCategories(file);

            Map<String, Object> response = createSuccessResponse("Bulk import completed", result);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error during bulk import: {}", e.getMessage(), e);
            return createErrorResponse("Failed to import categories: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Export categories to Excel
     */
    @GetMapping("/categories/export")
    public ResponseEntity<Map<String, Object>> exportCategories() {
        try {
            log.info("📤 Export categories request");

            byte[] excelData = categoryService.exportCategoriesToExcel();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Categories exported successfully");
            response.put("filename", "categories_export.xlsx");
            response.put("data", excelData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error exporting categories: {}", e.getMessage(), e);
            return createErrorResponse("Failed to export categories: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get category hierarchy (for dropdowns)
     */
    @GetMapping("/hierarchy")
    public ResponseEntity<Map<String, Object>> getCategoryHierarchy() {
        try {
            log.info("🌳 Get category hierarchy request");

            List<Map<String, Object>> hierarchy = categoryService.getCategoryHierarchy();

            Map<String, Object> response = createSuccessResponse("Category hierarchy retrieved successfully", hierarchy);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting category hierarchy: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve category hierarchy: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Search categories across all levels
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchCategories(@RequestParam String query, Pageable pageable) {
        try {
            log.info("🔍 Search categories: {}", query);

            Map<String, Object> searchResults = categoryService.searchAllCategories(query, pageable);

            Map<String, Object> response = createSuccessResponse("Search completed successfully", searchResults);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error searching categories: {}", e.getMessage(), e);
            return createErrorResponse("Failed to search categories: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get category statistics
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getCategoryStatistics() {
        try {
            log.info("📊 Get category statistics request");

            Map<String, Object> statistics = categoryService.getCategoryStatistics();

            Map<String, Object> response = createSuccessResponse("Category statistics retrieved successfully", statistics);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting category statistics: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve statistics: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Private helper methods

    private Map<String, Object> createSuccessResponse(String message, Object data) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", message);
        if (data != null) {
            response.put("data", data);
        }
        return response;
    }

    private ResponseEntity<Map<String, Object>> createErrorResponse(String message, HttpStatus status) {
        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("success", false);
        errorResponse.put("message", message);
        return ResponseEntity.status(status).body(errorResponse);
    }
}