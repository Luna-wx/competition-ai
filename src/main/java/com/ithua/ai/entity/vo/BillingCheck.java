package com.ithua.ai.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * AI 调用前收费形式与额度校验结果
 *
 * @author wx
 */
@Data
@AllArgsConstructor
public class BillingCheck implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否允许调用大模型 */
    private boolean allowed;

    /** 不允许时的提示信息 */
    private String message;

    /** 实际调用通道：PLATFORM / BYOK / FALLBACK */
    private String source;

    /** 本次计费单价（元） */
    private BigDecimal unitPrice;

    /** 是否计入扣费（额度或余额） */
    private boolean charged;
}
