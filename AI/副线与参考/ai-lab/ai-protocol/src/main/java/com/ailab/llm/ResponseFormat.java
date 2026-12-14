package com.ailab.llm;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 结构化输出开关，对应 OpenAI 协议的 response_format。
 * 目前只用到 {"type": "json_object"}，json_schema 严格模式留到后面再加。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseFormat(String type) {

    public static ResponseFormat jsonObject() {
        return new ResponseFormat("json_object");
    }
}
