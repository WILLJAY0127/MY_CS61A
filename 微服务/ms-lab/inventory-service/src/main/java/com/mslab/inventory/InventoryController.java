package com.mslab.inventory;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final AtomicLong hits = new AtomicLong();
    private final Map<String, Integer> stock = Map.of("A100", 10, "B200", 5);

    @Value("${server.port}")
    private int port;

    /**
     * delayMs 用来模拟慢接口，配合上游重试即可复现「重试风暴」。
     */
    @GetMapping("/{sku}")
    public Map<String, Object> stock(@PathVariable String sku,
                                     @RequestParam(defaultValue = "0") long delayMs)
            throws InterruptedException {
        hits.incrementAndGet();
        if (delayMs > 0) {
            Thread.sleep(delayMs);
        }
        return Map.of(
                "sku", sku,
                "stock", stock.getOrDefault(sku, 0),
                "servedBy", port
        );
    }

    /** 观察重试放大：请求数 / 调用次数。 */
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of("port", port, "hits", hits.get());
    }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        hits.set(0);
        return Map.of("port", port, "hits", 0);
    }

    /** 用来触发熔断：稳定返回 500。 */
    @GetMapping("/crash")
    public Map<String, Object> crash() {
        throw new IllegalStateException("inventory crashed on purpose");
    }
}
