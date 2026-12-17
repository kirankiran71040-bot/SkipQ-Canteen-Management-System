package com.canteen.web.controller;

import com.canteen.web.service.CanteenService;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class MenuController {

    private final CanteenService service;

    public MenuController(CanteenService service) {
        this.service = service;
    }

    @GetMapping("/menu")
    public List<Map<String, Object>> getMenu() {
        return service.getMenu();
    }
}
