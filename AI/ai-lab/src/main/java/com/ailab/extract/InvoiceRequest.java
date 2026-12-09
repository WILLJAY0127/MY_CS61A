package com.ailab.extract;

import jakarta.validation.constraints.NotBlank;

/** 发票抽取请求：先只接文本，后续接入文件上传时再扩展。 */
public record InvoiceRequest(
        @NotBlank(message = "text 不能为空") String text) {
}
