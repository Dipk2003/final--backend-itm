package com.itech.itech_backend.modules.employee.controller;

import com.itech.itech_backend.modules.city.model.City;
import com.itech.itech_backend.modules.dataentry.entity.State;
import com.itech.itech_backend.modules.city.service.CityService;
import com.itech.itech_backend.modules.dataentry.service.StateService;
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
@RequestMapping("/api/employee/location-management")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('DATA_ENTRY') or hasRole('ADMIN') or hasRole('EMPLOYEE')")
public class LocationManagementController {

    private final CityService cityService;
    private final StateService stateService;

    // ================================
    // STATE MANAGEMENT
    // ================================

    /**
     * Get all states with pagination
     */
    @GetMapping("/states")
    public ResponseEntity<Map<String, Object>> getAllStates(
            Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean isActive) {
        try {
            log.info("🏛️ Get states request - page: {}, size: {}, search: {}, country: {}, active: {}", 
                    pageable.getPageNumber(), pageable.getPageSize(), search, country, isActive);

            Page<State> states = stateService.getStatesWithFilters(pageable, search, country, isActive);
            
            Map<String, Object> response = createSuccessResponse("States retrieved successfully", states);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting states: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve states: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get state by ID
     */
    @GetMapping("/states/{id}")
    public ResponseEntity<Map<String, Object>> getStateById(@PathVariable Long id) {
        try {
            log.info("🔍 Get state by ID: {}", id);

            State state = stateService.getStateById(id);
            if (state == null) {
                return createErrorResponse("State not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("State retrieved successfully", state);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting state by ID: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve state: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Create new state
     */
    @PostMapping("/states")
    public ResponseEntity<Map<String, Object>> createState(@Valid @RequestBody State state) {
        try {
            log.info("✅ Create state request: {}", state.getName());

            State savedState = stateService.createState(state);

            Map<String, Object> response = createSuccessResponse("State created successfully", savedState);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid state data: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error creating state: {}", e.getMessage(), e);
            return createErrorResponse("Failed to create state: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update state
     */
    @PutMapping("/states/{id}")
    public ResponseEntity<Map<String, Object>> updateState(@PathVariable Long id, @Valid @RequestBody State state) {
        try {
            log.info("🔄 Update state request: ID {}", id);

            State updatedState = stateService.updateState(id, state);

            Map<String, Object> response = createSuccessResponse("State updated successfully", updatedState);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid state data or state not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error updating state: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update state: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Toggle state active status
     */
    @PatchMapping("/states/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleStateStatus(@PathVariable Long id) {
        try {
            log.info("🔄 Toggle state status: ID {}", id);

            State state = stateService.toggleStateStatus(id);

            Map<String, Object> response = createSuccessResponse("State status updated successfully", state);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ State not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error toggling state status: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update state status: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete state
     */
    @DeleteMapping("/states/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteState(@PathVariable Long id) {
        try {
            log.info("🗑️ Delete state request: ID {}", id);

            boolean deleted = stateService.deleteState(id);
            if (!deleted) {
                return createErrorResponse("Cannot delete state - it may have associated cities", HttpStatus.BAD_REQUEST);
            }

            Map<String, Object> response = createSuccessResponse("State deleted successfully", null);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ State not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error deleting state: {}", e.getMessage(), e);
            return createErrorResponse("Failed to delete state: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get states by country
     */
    @GetMapping("/states/by-country/{country}")
    public ResponseEntity<Map<String, Object>> getStatesByCountry(@PathVariable String country) {
        try {
            log.info("🏛️ Get states by country: {}", country);

            List<State> states = stateService.getStatesByCountry(country);

            Map<String, Object> response = createSuccessResponse("States retrieved successfully", states);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting states by country: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve states: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // CITY MANAGEMENT
    // ================================

    /**
     * Get all cities with pagination
     */
    @GetMapping("/cities")
    public ResponseEntity<Map<String, Object>> getAllCities(
            Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) Boolean isMajorCity) {
        try {
            log.info("🏙️ Get cities request - page: {}, size: {}, search: {}, state: {}, country: {}", 
                    pageable.getPageNumber(), pageable.getPageSize(), search, state, country);

            Page<City> cities = cityService.getCitiesWithFilters(pageable, search, state, country, isActive, isMajorCity);
            
            Map<String, Object> response = createSuccessResponse("Cities retrieved successfully", cities);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting cities: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get city by ID
     */
    @GetMapping("/cities/{id}")
    public ResponseEntity<Map<String, Object>> getCityById(@PathVariable Long id) {
        try {
            log.info("🔍 Get city by ID: {}", id);

            City city = cityService.getCityById(id);
            if (city == null) {
                return createErrorResponse("City not found", HttpStatus.NOT_FOUND);
            }

            Map<String, Object> response = createSuccessResponse("City retrieved successfully", city);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting city by ID: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve city: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Create new city
     */
    @PostMapping("/cities")
    public ResponseEntity<Map<String, Object>> createCity(@Valid @RequestBody City city) {
        try {
            log.info("✅ Create city request: {}", city.getName());

            City savedCity = cityService.createCity(city);

            Map<String, Object> response = createSuccessResponse("City created successfully", savedCity);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid city data: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error creating city: {}", e.getMessage(), e);
            return createErrorResponse("Failed to create city: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update city
     */
    @PutMapping("/cities/{id}")
    public ResponseEntity<Map<String, Object>> updateCity(@PathVariable Long id, @Valid @RequestBody City city) {
        try {
            log.info("🔄 Update city request: ID {}", id);

            City updatedCity = cityService.updateCity(id, city);

            Map<String, Object> response = createSuccessResponse("City updated successfully", updatedCity);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ Invalid city data or city not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.error("❌ Error updating city: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update city: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Toggle city active status
     */
    @PatchMapping("/cities/{id}/toggle-status")
    public ResponseEntity<Map<String, Object>> toggleCityStatus(@PathVariable Long id) {
        try {
            log.info("🔄 Toggle city status: ID {}", id);

            City city = cityService.toggleCityStatus(id);

            Map<String, Object> response = createSuccessResponse("City status updated successfully", city);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ City not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error toggling city status: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update city status: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Toggle city major status
     */
    @PatchMapping("/cities/{id}/toggle-major")
    public ResponseEntity<Map<String, Object>> toggleCityMajorStatus(@PathVariable Long id) {
        try {
            log.info("🔄 Toggle city major status: ID {}", id);

            City city = cityService.toggleCityMajorStatus(id);

            Map<String, Object> response = createSuccessResponse("City major status updated successfully", city);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ City not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error toggling city major status: {}", e.getMessage(), e);
            return createErrorResponse("Failed to update city major status: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Delete city
     */
    @DeleteMapping("/cities/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteCity(@PathVariable Long id) {
        try {
            log.info("🗑️ Delete city request: ID {}", id);

            boolean deleted = cityService.deleteCity(id);
            if (!deleted) {
                return createErrorResponse("Cannot delete city - it may have associated data", HttpStatus.BAD_REQUEST);
            }

            Map<String, Object> response = createSuccessResponse("City deleted successfully", null);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            log.warn("⚠️ City not found: {}", e.getMessage());
            return createErrorResponse(e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            log.error("❌ Error deleting city: {}", e.getMessage(), e);
            return createErrorResponse("Failed to delete city: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get cities by state
     */
    @GetMapping("/cities/by-state/{stateId}")
    public ResponseEntity<Map<String, Object>> getCitiesByState(@PathVariable Long stateId) {
        try {
            log.info("🏙️ Get cities by state ID: {}", stateId);

            List<City> cities = cityService.getCitiesByState(stateId);

            Map<String, Object> response = createSuccessResponse("Cities retrieved successfully", cities);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting cities by state: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get cities by state name
     */
    @GetMapping("/cities/by-state-name/{stateName}")
    public ResponseEntity<Map<String, Object>> getCitiesByStateName(@PathVariable String stateName) {
        try {
            log.info("🏙️ Get cities by state name: {}", stateName);

            List<City> cities = cityService.getCitiesByStateName(stateName);

            Map<String, Object> response = createSuccessResponse("Cities retrieved successfully", cities);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting cities by state name: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get major cities
     */
    @GetMapping("/cities/major")
    public ResponseEntity<Map<String, Object>> getMajorCities(
            @RequestParam(required = false) String country,
            Pageable pageable) {
        try {
            log.info("🏙️ Get major cities for country: {}", country);

            Page<City> cities = cityService.getMajorCities(country, pageable);

            Map<String, Object> response = createSuccessResponse("Major cities retrieved successfully", cities);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting major cities: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve major cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // BULK OPERATIONS
    // ================================

    /**
     * Bulk import states from Excel
     */
    @PostMapping("/states/bulk-import")
    public ResponseEntity<Map<String, Object>> bulkImportStates(@RequestParam("file") MultipartFile file) {
        try {
            log.info("📁 Bulk import states from file: {}", file.getOriginalFilename());

            Map<String, Object> result = stateService.bulkImportStates(file);

            Map<String, Object> response = createSuccessResponse("Bulk import completed", result);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error during bulk import states: {}", e.getMessage(), e);
            return createErrorResponse("Failed to import states: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Bulk import cities from Excel
     */
    @PostMapping("/cities/bulk-import")
    public ResponseEntity<Map<String, Object>> bulkImportCities(@RequestParam("file") MultipartFile file) {
        try {
            log.info("📁 Bulk import cities from file: {}", file.getOriginalFilename());

            Map<String, Object> result = cityService.bulkImportCities(file);

            Map<String, Object> response = createSuccessResponse("Bulk import completed", result);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error during bulk import cities: {}", e.getMessage(), e);
            return createErrorResponse("Failed to import cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Export states to Excel
     */
    @GetMapping("/states/export")
    public ResponseEntity<Map<String, Object>> exportStates() {
        try {
            log.info("📤 Export states request");

            byte[] excelData = stateService.exportStatesToExcel();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "States exported successfully");
            response.put("filename", "states_export.xlsx");
            response.put("data", excelData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error exporting states: {}", e.getMessage(), e);
            return createErrorResponse("Failed to export states: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Export cities to Excel
     */
    @GetMapping("/cities/export")
    public ResponseEntity<Map<String, Object>> exportCities() {
        try {
            log.info("📤 Export cities request");

            byte[] excelData = cityService.exportCitiesToExcel();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Cities exported successfully");
            response.put("filename", "cities_export.xlsx");
            response.put("data", excelData);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error exporting cities: {}", e.getMessage(), e);
            return createErrorResponse("Failed to export cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // ================================
    // UTILITY ENDPOINTS
    // ================================

    /**
     * Search locations (states and cities)
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchLocations(
            @RequestParam String query,
            @RequestParam(required = false) String type, // 'state', 'city', or null for both
            Pageable pageable) {
        try {
            log.info("🔍 Search locations: query={}, type={}", query, type);

            Map<String, Object> searchResults = cityService.searchLocations(query, type, pageable);

            Map<String, Object> response = createSuccessResponse("Search completed successfully", searchResults);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error searching locations: {}", e.getMessage(), e);
            return createErrorResponse("Failed to search locations: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get location statistics
     */
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getLocationStatistics() {
        try {
            log.info("📊 Get location statistics request");

            Map<String, Object> statistics = new HashMap<>();
            statistics.put("stateStats", stateService.getStateStatistics());
            statistics.put("cityStats", cityService.getCityStatistics());

            Map<String, Object> response = createSuccessResponse("Location statistics retrieved successfully", statistics);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting location statistics: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve statistics: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get location hierarchy (for dropdowns)
     */
    @GetMapping("/hierarchy")
    public ResponseEntity<Map<String, Object>> getLocationHierarchy(@RequestParam(required = false) String country) {
        try {
            log.info("🌳 Get location hierarchy for country: {}", country);

            Map<String, Object> hierarchy = cityService.getLocationHierarchy(country);

            Map<String, Object> response = createSuccessResponse("Location hierarchy retrieved successfully", hierarchy);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting location hierarchy: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve location hierarchy: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Validate pincode/postal code
     */
    @PostMapping("/validate-pincode")
    public ResponseEntity<Map<String, Object>> validatePincode(@RequestBody Map<String, String> request) {
        try {
            String pincode = request.get("pincode");
            String country = request.get("country");
            
            log.info("✅ Validate pincode: {} for country: {}", pincode, country);

            Map<String, Object> validationResult = cityService.validatePincode(pincode, country);

            Map<String, Object> response = createSuccessResponse("Pincode validation completed", validationResult);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error validating pincode: {}", e.getMessage(), e);
            return createErrorResponse("Failed to validate pincode: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get cities within radius
     */
    @GetMapping("/cities/nearby")
    public ResponseEntity<Map<String, Object>> getCitiesWithinRadius(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam Double radiusKm,
            Pageable pageable) {
        try {
            log.info("📍 Get cities within {} km of coordinates: {}, {}", radiusKm, latitude, longitude);

            Page<City> cities = cityService.getCitiesWithinRadius(latitude, longitude, radiusKm, pageable);

            Map<String, Object> response = createSuccessResponse("Nearby cities retrieved successfully", cities);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("❌ Error getting nearby cities: {}", e.getMessage(), e);
            return createErrorResponse("Failed to retrieve nearby cities: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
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