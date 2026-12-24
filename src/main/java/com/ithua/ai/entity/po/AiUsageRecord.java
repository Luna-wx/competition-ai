package com.ithua.ai.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI 调用用量与计费流水表
 *
 * @author wx
 * @since 2026-12-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("ai_usage_record")
public class AiUsageRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    /** 业务类型：qa / polish / proposal / roadshow */
    private String chatType;

    private String provider;

    private String model;

    /** 收费形式：FREE / BYOK / PREPAID / PAY_PER_USE */
    private String billingMode;

    /** 实际通道：PLATFORM（平台默认） / BYOK（用户自带密钥） / FALLBACK（本地降级） */
    private String source;

    private Integer promptTokens;

    private Integer completionTokens;

    private Integer totalTokens;

    /** 本次计费金额（元） */
    private BigDecimal cost;

    /** 是否实际扣减了额度或余额：1 是 / 0 否 */
    private Integer charged;

    /** 调用是否成功：1 成功 / 0 失败或降级 */
    private Integer success;

    /** 失败或提示信息 */
    private String message;

    private LocalDateTime createTime;
}
