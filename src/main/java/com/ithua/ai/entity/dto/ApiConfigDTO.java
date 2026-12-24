package com.ithua.ai.entity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 用户 API 配置保存请求
 *
 * @author wx
 */
@Data
public class ApiConfigDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 服务商：deepseek / openai / qwen / custom */
    @NotBlank(message = "请选择服务商")
    @Pattern(regexp = "deepseek|openai|qwen|custom", message = "不支持的服务商")
    private String provider;

    /** 收费形式：FREE / BYOK / PREPAID / PAY_PER_USE */
    @NotBlank(message = "请选择收费形式")
    @Pattern(regexp = "FREE|BYOK|PREPAID|PAY_PER_USE", message = "不支持的收费形式")
    private String billingMode;

    /** API 密钥明文（为空表示清空或沿用旧密钥，由服务层按 saveKey 决定） */
    @Size(max = 512, message = "API Key 长度不能超过 512")
    private String apiKey;

    /** 是否更新/清空密钥：keep 沿用、clear 清空、update 更新 */
    private String keyAction;

    /** 自定义接口地址 */
    @Size(max = 256, message = "接口地址长度不能超过 256")
    private String baseUrl;

    /** 模型名称 */
    @Size(max = 80, message = "模型名称长度不能超过 80")
    private String model;

    /** 是否启用：1 启用 / 0 停用 */
    private Integer status;

    /** 预付费单次单价（元/次，可选） */
    private BigDecimal unitPrice;

    /** 备注 */
    @Size(max = 255, message = "备注长度不能超过 255")
    private String remark;
}
