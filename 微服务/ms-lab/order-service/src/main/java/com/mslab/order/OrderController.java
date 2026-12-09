package com.mslab.order;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/order")
public class OrderController {

    private final InventoryClient inventoryClient;

    public OrderController(InventoryClient inventoryClient) {
        this.inventoryClient = inventoryClient;
    }

    @GetMapping("/{sku}")
    public Map<String, Object> create(@PathVariable String sku,
                                      @RequestParam(defaultValue = "0") long delayMs) {
        Map<String, Object> inventory = inventoryClient.stock(sku, delayMs);
        return Map.of(
                "sku", sku,
                "inventory", inventory,
                "status", "CREATED"
        );
    }
}
