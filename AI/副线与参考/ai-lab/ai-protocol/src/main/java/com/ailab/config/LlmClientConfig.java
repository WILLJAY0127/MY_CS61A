package com.ailab.config;

import io.netty.channel.ChannelOption;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
public class LlmClientConfig {

    /**
     * 单独给大模型调用配一个 WebClient：默认超时、连接池都和其他下游隔开。
     * baseUrl 支持千帆 v2 的 OpenAI 兼容地址，也支持任意兼容 /chat/completions 的服务。
     */
    @Bean
    public WebClient llmWebClient(LlmProperties properties) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) properties.connectTimeout().toMillis())
                .responseTimeout(properties.readTimeout());

        return WebClient.builder()
                .baseUrl(properties.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }
}
