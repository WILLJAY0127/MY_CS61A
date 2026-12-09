package com.mslab.order;

import java.util.concurrent.TimeUnit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import feign.Request;
import feign.Retryer;

@Configuration
public class FeignConfig {

    /**
     * 读超时 1s，重试 3 次：配合 inventory 的 delayMs=2000，
     * 一次下单请求会让库存服务收到 3 次调用，这就是重试放大。
     * 复现完记得改回 1 次，并加幂等。
     */
    @Bean
    public Request.Options options() {
        return new Request.Options(500, TimeUnit.MILLISECONDS, 1000, TimeUnit.MILLISECONDS, true);
    }

    @Bean
    public Retryer retryer() {
        return new Retryer.Default(100, 1000, 3);
    }
}
