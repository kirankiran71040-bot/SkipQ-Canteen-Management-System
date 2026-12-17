package com.canteen.web.controller;

import com.canteen.web.service.CanteenService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.*;

@RestController
@RequestMapping("/api/chef")
public class ChefController {

    private final CanteenService service;

    public ChefController(CanteenService service) {
        this.service = service;
    }

    @GetMapping("/orders")
    public List<Map<String, Object>> getOrders() {
        return service.getOrders();
    }

    @PostMapping("/start")
    public ResponseEntity<?> startCooking() {

        try {
            return ResponseEntity.ok(service.startCooking());

        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(
                Map.of("error", e.getMessage())
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(503).body(
                Map.of("error", "Processing interrupted")
            );
        }
    }

    @PostMapping("/ready/{id}")
    public ResponseEntity<?> markReady(
            @PathVariable("id") int id) {

        try {
            return ResponseEntity.ok(service.markReady(id));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404).body(
                Map.of("error", e.getMessage())
            );

        } catch (IllegalStateException e) {
            return ResponseEntity.status(409).body(
                Map.of("error", e.getMessage())
            );
        }
    }
}
