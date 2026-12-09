package com.ailab.extract;

import java.math.BigDecimal;

/**
 * 发票抽取结果。这就是「模型输出 -> 业务对象」的契约，
 * 模型只能在这几个字段上填值，多余字段一律丢掉。
 */
public record InvoiceFields(
        String invoiceNo,
        String invoiceDate,
        BigDecimal amount,
        BigDecimal taxAmount,
        String buyer,
        String seller) {
}
