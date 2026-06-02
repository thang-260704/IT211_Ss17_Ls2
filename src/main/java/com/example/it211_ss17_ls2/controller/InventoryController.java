package com.example.it211_ss17_ls2.controller;

import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    @GetMapping
    public List<String> getInventory() {
        return Arrays.asList(
                "Laptop - 10",
                "Mouse - 50",
                "Keyboard - 25"
        );
    }

    @PostMapping
    public String addProduct() {
        return "Product added successfully";
    }

    @PutMapping("/{id}")
    public String updateProduct(
            @PathVariable Long id
    ) {
        return "Product " + id + " updated successfully";
    }

    @DeleteMapping("/{id}")
    public String deleteProduct(
            @PathVariable Long id
    ) {
        return "Product " + id + " deleted successfully";
    }
}