package com.canteen.web.controller;

import com.canteen.web.service.CanteenService;
import com.canteen.web.repository.UserRepository;
import com.canteen.exception.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.security.Principal;
import java.sql.SQLException;
import java.util.*;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final CanteenService service;
    private final UserRepository users;

    public OrderController(
            CanteenService service,
            UserRepository users) {

        this.service = service;
        this.users = users;
    }

    public record OrderRequest(
        String itemName,
        int quantity,
        String spiceLevel
    ) {}

    private int getUserId(Principal principal)
            throws SQLException {

        if (principal == null) {
            throw new SecurityException(
                "Authentication required."
            );
        }

        var account = users.findByEmail(
            principal.getName()
        );

        if (account == null ||
            !"STUDENT".equals(account.role())) {

            throw new SecurityException(
                "Student account required."
            );
        }

        return account.id();
    }

    @PostMapping("/orders")
    public ResponseEntity<?> placeOrder(
            @RequestBody OrderRequest request,
            Principal principal) {

        try {

            int userId = getUserId(principal);

            return ResponseEntity.status(201).body(
                service.placeOrder(
                    userId,
                    request.itemName(),
                    request.quantity(),
                    request.spiceLevel()
                )
            );

        } catch (SecurityException e) {

            return ResponseEntity.status(403).body(
                Map.of("error", "Access denied")
            );

        } catch (ItemSoldOutException |
                 IllegalStateException e) {

            return ResponseEntity.status(409).body(
                Map.of("error", e.getMessage())
            );

        } catch (LowWalletBalanceException |
                 IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                Map.of("error", e.getMessage())
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return ResponseEntity.status(503).body(
                Map.of("error", "Order interrupted")
            );

        } catch (Exception e) {

            return ResponseEntity.internalServerError().body(
                Map.of("error", "Unable to process order")
            );
        }
    }

    @GetMapping("/orders")
    public ResponseEntity<?> getOrders(
            Principal principal) {

        try {

            int userId = getUserId(principal);

            return ResponseEntity.ok(
                service.getOrders(userId)
            );

        } catch (SecurityException e) {

            return ResponseEntity.status(403).body(
                Map.of("error", "Access denied")
            );

        } catch (Exception e) {

            return ResponseEntity.internalServerError().body(
                Map.of("error", "Unable to load orders")
            );
        }
    }

    @GetMapping("/wallet")
    public ResponseEntity<?> getWallet(
            Principal principal) {

        try {

            int userId = getUserId(principal);

            return ResponseEntity.ok(
                service.getWallet(userId)
            );

        } catch (SecurityException e) {

            return ResponseEntity.status(403).body(
                Map.of("error", "Access denied")
            );

        } catch (Exception e) {

            return ResponseEntity.internalServerError().body(
                Map.of("error", "Unable to load wallet")
            );
        }
    }
}
