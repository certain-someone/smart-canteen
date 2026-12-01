package com.smartcanteen.controller;

import com.smartcanteen.dto.MenuDtos.*;
import com.smartcanteen.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/menu")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<FoodItemResponse>> listActiveMenu() {
        return ResponseEntity.ok(menuService.getActiveMenu());
    }

    @GetMapping("/menu/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<FoodItemResponse> getMenuItem(@PathVariable Long id) {
        return ResponseEntity.ok(menuService.getMenuItem(id));
    }

    @GetMapping("/admin/menu")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<FoodItemResponse>> listAllMenuForAdmin() {
        return ResponseEntity.ok(menuService.getAllMenuForAdmin());
    }

    @PostMapping("/admin/menu")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FoodItemResponse> createItem(@Valid @RequestBody FoodItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(menuService.createItem(request));
    }

    @PutMapping("/admin/menu/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FoodItemResponse> updateItem(
            @PathVariable Long id,
            @Valid @RequestBody FoodItemRequest request
    ) {
        return ResponseEntity.ok(menuService.updateItem(id, request));
    }

    @PatchMapping("/admin/menu/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public ResponseEntity<FoodItemResponse> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody AvailabilityRequest request
    ) {
        return ResponseEntity.ok(menuService.updateAvailability(id, request.available()));
    }

    @PatchMapping("/admin/menu/{id}/compulsory-payment")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FoodItemResponse> updateCompulsoryPayment(
            @PathVariable Long id,
            @Valid @RequestBody CompulsoryPaymentRequest request
    ) {
        return ResponseEntity.ok(
                menuService.updateCompulsoryPayment(id, request.compulsoryPayment())
        );
    }

    @DeleteMapping("/admin/menu/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FoodItemResponse> deactivateItem(@PathVariable Long id) {
        return ResponseEntity.ok(menuService.deactivateItem(id));
    }

    @PatchMapping("/admin/menu/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<FoodItemResponse> reactivateItem(@PathVariable Long id) {
        return ResponseEntity.ok(menuService.reactivateItem(id));
    }
}
