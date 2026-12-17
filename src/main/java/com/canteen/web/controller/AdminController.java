package com.canteen.web.controller;

import com.canteen.web.service.CanteenService;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final CanteenService service;

    public AdminController(CanteenService service) {
        this.service = service;
    }

    @GetMapping("/menu")
    public List<Map<String, Object>> getMenu() {
        return service.getMenu();
    }

    @GetMapping("/orders")
    public List<Map<String, Object>> getOrders() {
        return service.getOrders();
    }

    public record RestockRequest(int quantity) {}

    @PostMapping("/restock/{id}")
    public org.springframework.http.ResponseEntity<?> restock(
            @PathVariable("id") int id,
            @RequestBody RestockRequest request) {

        try {

            return org.springframework.http.ResponseEntity.ok(
                service.restock(id, request.quantity())
            );

        } catch (IllegalArgumentException e) {

            return org.springframework.http.ResponseEntity
                .badRequest().body(Map.of("error", e.getMessage()));

        } catch (Exception e) {

            return org.springframework.http.ResponseEntity
                .status(500).body(Map.of("error", "Restocking failed."));
        }
    }
}
