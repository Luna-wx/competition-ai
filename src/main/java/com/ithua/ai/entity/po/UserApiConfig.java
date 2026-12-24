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
 * 用户 API 配置与收费形式表
 * <p>
 * 每个用户可独立配置自己的大模型 API（服务商、密钥、接口地址、模型），
 * 并选择收费形式：FREE（平台免费额度）/ BYOK（自带密钥）/ PREPAID（预付费余额）/ PAY_PER_USE（按次计费）。
 *
 * @author wx
 * @since 2026-12-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("user_api_config")
public class UserApiConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 用户 ID（与 sys_user.id 对应，唯一） */
    private Long userId;

    /** 服务商：deepseek / openai / qwen / custom */
    private String provider;

    /** AES 加密后的 API 密钥（可空，空表示使用平台默认密钥） */
    private String apiKey;

    /** 自定义 API 地址（OpenAI 兼容协议，可空） */
    private String baseUrl;

    /** 模型名称（可空，空表示使用平台默认模型） */
    private String model;

    /** 收费形式：FREE / BYOK / PREPAID / PAY_PER_USE */
    private String billingMode;

    /** 平台赠送免费额度（次数） */
    private Integer quota;

    /** 已调用次数 */
    private Integer usedCount;

    /** 预付费余额（元） */
    private BigDecimal balance;

    /** 单次计费单价（元/次） */
    private BigDecimal unitPrice;

    /** 是否启用自定义配置：1 启用 / 0 停用（停用则回退平台默认通道） */
    private Integer status;

    /** 备注 */
    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
