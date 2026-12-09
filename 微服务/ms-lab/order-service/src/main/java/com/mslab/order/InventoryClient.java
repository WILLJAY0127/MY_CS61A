package com.mslab.order;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** name 走 Nacos 服务发现，不写死 IP。 */
@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @GetMapping("/inventory/{sku}")
    Map<String, Object> stock(@PathVariable("sku") String sku,
                              @RequestParam("delayMs") long delayMs);
}
