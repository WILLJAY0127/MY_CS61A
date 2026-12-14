package com.ailab.extract;

import com.ailab.llm.ChatMessage;
import com.ailab.llm.ChatRequest;
import com.ailab.llm.LlmClient;
import com.ailab.llm.ResponseFormat;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;

/**
 * JSON Mode 抽取发票字段。
 * 三步：强制模型输出 JSON -> 反序列化成对象 -> 业务校验。
 * 校验失败不是「模型坏了」，而是这条数据不可信，必须显式报错。
 */
@Service
public class InvoiceExtractor {

    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");

    private static final String SYSTEM_PROMPT = """
            你是发票信息抽取器。只输出一个 JSON 对象，不要输出解释、不要加 markdown 代码块。
            JSON 必须包含且仅包含这些字段：
            - invoiceNo: 发票号码，字符串
            - invoiceDate: 开票日期，格式 yyyy-MM-dd
            - amount: 价税合计金额，数字（不带货币符号）
            - taxAmount: 税额，数字
            - buyer: 购买方名称，字符串
            - seller: 销售方名称，字符串
            原文中找不到的字段填 null。
            """;

    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    public InvoiceExtractor(LlmClient llmClient, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.objectMapper = objectMapper.copy()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public Mono<InvoiceFields> extract(String text) {
        ChatRequest request = new ChatRequest(
                List.of(ChatMessage.system(SYSTEM_PROMPT), ChatMessage.user(text)),
                null,
                0.0,                 // 抽取任务温度必须接近 0，别让模型发挥
                null,
                800,
                null,
                null,
                ResponseFormat.jsonObject());

        return llmClient.chat(request)
                .map(response -> parse(response.content()))
                // JSON 不合法时给模型一次自我修正的机会
                .onErrorResume(error -> {
                    if (error instanceof InvalidModelOutputException) {
                        return llmClient.chat(request).map(response -> parse(response.content()));
                    }
                    return Mono.error(error);
                });
    }

    private InvoiceFields parse(String content) {
        String json = stripCodeFence(content);
        InvoiceFields fields;
        try {
            fields = objectMapper.readValue(json, InvoiceFields.class);
        } catch (Exception e) {
            throw new InvalidModelOutputException("模型输出不是合法 JSON: " + brief(json), e);
        }
        validate(fields);
        return fields;
    }

    /** 有些模型仍会包一层 ```json ... ```，这里做容错，但不能掩盖真正的格式错误。 */
    private String stripCodeFence(String content) {
        if (content == null) {
            return "";
        }
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceAll("\\s*```$", "");
        }
        return trimmed.trim();
    }

    private void validate(InvoiceFields fields) {
        if (isBlank(fields.invoiceNo())) {
            throw new InvalidModelOutputException("缺少发票号 invoiceNo");
        }
        if (fields.invoiceDate() == null || !DATE.matcher(fields.invoiceDate()).matches()) {
            throw new InvalidModelOutputException("开票日期格式不合法: " + fields.invoiceDate());
        }
        if (fields.amount() == null || fields.amount().compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidModelOutputException("金额不合法: " + fields.amount());
        }
        if (isBlank(fields.buyer())) {
            throw new InvalidModelOutputException("缺少购买方 buyer");
        }
        if (isBlank(fields.seller())) {
            throw new InvalidModelOutputException("缺少销售方 seller");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String brief(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 200 ? value : value.substring(0, 200) + "...";
    }
}
