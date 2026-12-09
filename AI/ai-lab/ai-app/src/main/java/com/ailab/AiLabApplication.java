package com.ailab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AiLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiLabApplication.class, args);
    }
}
