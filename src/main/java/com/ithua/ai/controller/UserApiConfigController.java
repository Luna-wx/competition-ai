package com.ithua.ai.controller;

import com.ithua.ai.constants.ApiConfigConstants;
import com.ithua.ai.entity.dto.ApiConfigDTO;
import com.ithua.ai.entity.po.AiUsageRecord;
import com.ithua.ai.entity.vo.ApiConfigVO;
import com.ithua.ai.entity.vo.PageResult;
import com.ithua.ai.entity.vo.Result;
import com.ithua.ai.service.IAiUsageRecordService;
import com.ithua.ai.service.IUserApiConfigService;
import com.ithua.ai.util.UserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户 API 配置中心接口（所有登录用户可用，按登录用户隔离）
 * <p>
 * 用户可自行配置大模型 API（服务商、密钥、接口地址、模型）与收费形式，
 * 并查看自己的用量与计费流水；密钥加密存储、脱敏返回。
 *
 * @author wx
 */
@RestController
@RequestMapping("/api/api-config")
@RequiredArgsConstructor
public class UserApiConfigController {

    private final IUserApiConfigService configService;
    private final IAiUsageRecordService usageRecordService;

    /** 获取当前用户的 API 配置与用量概览（密钥脱敏） */
    @GetMapping
    public Result<ApiConfigVO> get() {
        return Result.success(configService.getVO(UserContext.require().getUserId()));
    }

    /** 获取服务商预设与收费形式说明 */
    @GetMapping("/plans")
    public Result<Map<String, Object>> plans() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("providers", ApiConfigConstants.PROVIDERS());
        map.put("billingModes", ApiConfigConstants.BILLING_MODES());
        map.put("defaultQuota", ApiConfigConstants.DEFAULT_QUOTA);
        map.put("defaultUnitPrice", ApiConfigConstants.DEFAULT_UNIT_PRICE);
        return Result.success(map);
    }

    /** 保存或更新当前用户的 API 配置 */
    @PutMapping
    public Result<ApiConfigVO> save(@Valid @RequestBody ApiConfigDTO dto) {
        Long userId = UserContext.require().getUserId();
        configService.save(userId, dto);
        return Result.success("API 配置已保存", configService.getVO(userId));
    }

    /** 恢复平台默认配置（删除用户自定义配置） */
    @DeleteMapping
    public Result<ApiConfigVO> reset() {
        Long userId = UserContext.require().getUserId();
        configService.reset(userId);
        return Result.success("已恢复平台默认配置", configService.getVO(userId));
    }

    /** 测试当前所填 API 配置连通性（不落库） */
    @PostMapping("/test")
    public Result<Map<String, Object>> test(@Valid @RequestBody ApiConfigDTO dto) {
        Map<String, Object> res = configService.testConnection(UserContext.require().getUserId(), dto);
        if (Boolean.TRUE.equals(res.get("success"))) {
            return Result.success("API 连接成功", res);
        }
        return Result.error(String.valueOf(res.getOrDefault("message", "API 连接失败")));
    }

    /** 分页查询当前用户 AI 用量与计费流水 */
    @GetMapping("/usage")
    public Result<PageResult<AiUsageRecord>> usage(@RequestParam(required = false) String chatType,
                                                   @RequestParam(defaultValue = "1") long current,
                                                   @RequestParam(defaultValue = "10") long size) {
        return Result.success(usageRecordService.pageByUser(UserContext.require().getUserId(), chatType, current, size));
    }

    /** 模拟充值（预付费模式，演示用途，金额 1—1000 元） */
    @PostMapping("/recharge")
    public Result<Map<String, Object>> recharge(@RequestBody Map<String, Object> body) {
        Object raw = body == null ? null : body.get("amount");
        BigDecimal amount = null;
        if (raw != null) {
            try {
                amount = new BigDecimal(String.valueOf(raw));
            } catch (NumberFormatException e) {
                return Result.error("充值金额格式不正确");
            }
        }
        BigDecimal balance = configService.recharge(UserContext.require().getUserId(), amount);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("balance", balance);
        return Result.success("充值成功，当前余额 ¥" + balance, res);
    }
}
