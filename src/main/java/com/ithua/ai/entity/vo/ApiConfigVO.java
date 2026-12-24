package com.ithua.ai.entity.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 用户 API 配置中心展示对象（密钥脱敏，绝不返回明文或密文）
 *
 * @author wx
 */
@Data
public class ApiConfigVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long userId;
    private String provider;

    /** 脱敏后的密钥，如 sk-********abcd；未配置时为空 */
    private String apiKeyMasked;

    /** 是否已配置自定义密钥 */
    private boolean hasApiKey;

    private String baseUrl;
    private String model;
    private String billingMode;

    /** 收费形式中文名 */
    private String billingLabel;

    /** 平台赠送免费额度（次） */
    private Integer quota;

    /** 已调用次数 */
    private Integer usedCount;

    /** 免费剩余次数 */
    private Integer remainingQuota;

    /** 预付费余额（元） */
    private BigDecimal balance;

    /** 单次计费单价（元/次） */
    private BigDecimal unitPrice;

    /** 是否启用自定义配置 */
    private Integer status;

    private String remark;

    /** 累计调用次数（含降级） */
    private Integer totalCalls;

    /** 累计成功调用次数 */
    private Integer successCalls;

    /** 累计消耗 tokens */
    private Long totalTokens;

    /** 累计计费金额（元） */
    private BigDecimal totalCost;

    /** 平台默认接口地址（用于前端提示） */
    private String platformBaseUrl;

    /** 平台默认模型 */
    private String platformModel;

    /** 当前登录用户是否管理员 */
    private boolean admin;
}
