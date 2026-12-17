package com.canteen.web.controller;

import com.canteen.web.repository.UserRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import java.security.Principal;
import java.sql.SQLException;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository users;

    public AuthController(UserRepository users) {
        this.users = users;
    }

    public record Registration(
        String name,
        String email,
        String password
    ) {}

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {

        return Map.of(
            "token", token.getToken(),
            "headerName", token.getHeaderName()
        );
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody Registration request) {

        try {

            int id = users.registerStudent(
                request.name(),
                request.email(),
                request.password()
            );

            return ResponseEntity.status(201).body(
                Map.of(
                    "message", "Account created successfully.",
                    "userId", id
                )
            );

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                Map.of("error", e.getMessage())
            );

        } catch (SQLException e) {

            if (e.getErrorCode() == 19) {

                return ResponseEntity.status(409).body(
                    Map.of("error", "Account could not be created. Email may already exist.")
                );
            }

            return ResponseEntity.internalServerError().body(
                Map.of("error", "Registration unavailable.")
            );
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Principal principal)
            throws SQLException {

        var account = users.findByEmail(principal.getName());

        if (account == null) {
            return ResponseEntity.status(404).build();
        }

        return ResponseEntity.ok(Map.of(
            "id", account.id(),
            "name", account.name(),
            "email", account.email(),
            "role", account.role()
        ));
    }
}
