package com.ithua.ai.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.ithua.ai.config.DynamicChatClientFactory;
import com.ithua.ai.constants.ApiConfigConstants;
import com.ithua.ai.entity.dto.ApiConfigDTO;
import com.ithua.ai.entity.po.AiUsageRecord;
import com.ithua.ai.entity.po.UserApiConfig;
import com.ithua.ai.entity.vo.ApiConfigVO;
import com.ithua.ai.entity.vo.BillingCheck;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.exception.BusinessException;
import com.ithua.ai.mapper.UserApiConfigMapper;
import com.ithua.ai.service.IAiUsageRecordService;
import com.ithua.ai.service.IOperationLogService;
import com.ithua.ai.service.IUserApiConfigService;
import com.ithua.ai.util.ApiKeyCrypto;
import com.ithua.ai.util.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户 API 配置与收费形式服务实现
 * <p>
 * 1. 每个用户拥有独立配置（user_id 唯一），密钥经 AES 加密后落库，前端只收到脱敏串；
 * 2. 四种收费形式：FREE 平台赠送额度、BYOK 自带密钥、PREPAID 预付费余额、PAY_PER_USE 按次计费；
 * 3. 每次 AI 调用前校验额度/余额并决定通道，调用后扣减额度/余额并写入用量流水；
 * 4. 用户未配置或停用自定义配置时，自动回退平台默认 ChatClient，保证系统开箱即用。
 *
 * @author wx
 * @since 2026-12-24
 */
@Slf4j
@Service
public class UserApiConfigServiceImpl extends ServiceImpl<UserApiConfigMapper, UserApiConfig>
        implements IUserApiConfigService {

    private final ApiKeyCrypto crypto;
    private final IAiUsageRecordService usageService;
    private final IOperationLogService operationLogService;
    private final DynamicChatClientFactory clientFactory;

    @Value("${spring.ai.openai.base-url:https://api.deepseek.com}")
    private String platformBaseUrl;

    @Value("${spring.ai.openai.chat.options.model:deepseek-chat}")
    private String platformModel;

    public UserApiConfigServiceImpl(ApiKeyCrypto crypto, IAiUsageRecordService usageService,
                                    IOperationLogService operationLogService, DynamicChatClientFactory clientFactory) {
        this.crypto = crypto;
        this.usageService = usageService;
        this.operationLogService = operationLogService;
        this.clientFactory = clientFactory;
    }

    @Override
    public UserApiConfig getOrInit(Long userId) {
        UserApiConfig cfg = lambdaQuery().eq(UserApiConfig::getUserId, userId).one();
        if (cfg != null) {
            return cfg;
        }
        return new UserApiConfig()
                .setUserId(userId)
                .setProvider("deepseek")
                .setBillingMode(ApiConfigConstants.BILLING_FREE)
                .setQuota(ApiConfigConstants.DEFAULT_QUOTA)
                .setUsedCount(0)
                .setBalance(BigDecimal.ZERO)
                .setUnitPrice(ApiConfigConstants.DEFAULT_UNIT_PRICE)
                .setStatus(1);
    }

    @Override
    public ApiConfigVO getVO(Long userId) {
        UserApiConfig cfg = getOrInit(userId);
        Map<String, Object> summary = usageService.summary(userId);
        ApiConfigVO vo = new ApiConfigVO();
        vo.setId(cfg.getId());
        vo.setUserId(userId);
        vo.setProvider(cfg.getProvider());
        String cipher = cfg.getApiKey();
        vo.setHasApiKey(cipher != null && !cipher.isBlank());
        vo.setApiKeyMasked(crypto.maskCipher(cipher));
        vo.setBaseUrl(cfg.getBaseUrl());
        vo.setModel(cfg.getModel());
        vo.setBillingMode(cfg.getBillingMode());
        Map<String, Map<String, Object>> modes = ApiConfigConstants.BILLING_MODES();
        Map<String, Object> modeInfo = modes.get(cfg.getBillingMode());
        vo.setBillingLabel(modeInfo == null ? "平台免费额度" : String.valueOf(modeInfo.get("label")));
        int quota = cfg.getQuota() == null ? ApiConfigConstants.DEFAULT_QUOTA : cfg.getQuota();
        int used = cfg.getUsedCount() == null ? 0 : cfg.getUsedCount();
        vo.setQuota(quota);
        vo.setUsedCount(used);
        vo.setRemainingQuota(Math.max(0, quota - used));
        vo.setBalance(cfg.getBalance() == null ? BigDecimal.ZERO : cfg.getBalance());
        vo.setUnitPrice(cfg.getUnitPrice() == null ? ApiConfigConstants.DEFAULT_UNIT_PRICE : cfg.getUnitPrice());
        vo.setStatus(cfg.getStatus() == null ? 1 : cfg.getStatus());
        vo.setRemark(cfg.getRemark());
        vo.setTotalCalls((Integer) summary.get("totalCalls"));
        vo.setSuccessCalls((Integer) summary.get("successCalls"));
        vo.setTotalTokens((Long) summary.get("totalTokens"));
        vo.setTotalCost((BigDecimal) summary.get("totalCost"));
        vo.setPlatformBaseUrl(platformBaseUrl);
        vo.setPlatformModel(platformModel);
        LoginUser user = UserContext.get();
        vo.setAdmin(user != null && user.isAdmin());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(Long userId, ApiConfigDTO dto) {
        LoginUser user = UserContext.require();
        UserApiConfig cfg = getOrInit(userId);
        boolean existed = cfg.getId() != null;
        cfg.setProvider(dto.getProvider());
        cfg.setBillingMode(dto.getBillingMode());
        cfg.setBaseUrl(blankToNull(dto.getBaseUrl()));
        cfg.setModel(blankToNull(dto.getModel()));
        cfg.setStatus(dto.getStatus() == null ? 1 : (dto.getStatus() == 1 ? 1 : 0));
        cfg.setRemark(blankToNull(dto.getRemark()));
        if (dto.getUnitPrice() != null) {
            if (dto.getUnitPrice().compareTo(new BigDecimal("0.001")) < 0
                    || dto.getUnitPrice().compareTo(new BigDecimal("10")) > 0) {
                throw new BusinessException("单次计费单价需在 0.001—10 元之间");
            }
            cfg.setUnitPrice(dto.getUnitPrice());
        }
        if ("custom".equals(dto.getProvider()) && isBlank(cfg.getBaseUrl())) {
            throw new BusinessException("选择自定义服务商时必须填写 OpenAI 兼容接口地址");
        }

        // 密钥处理：clear 清空 / 填写了新密钥则加密覆盖 / 其余一律沿用旧密钥
        // 说明：表单提示「为空表示沿用已保存密钥」，因此即使 keyAction=update 但未填新密钥，
        // 也应沿用旧密钥，避免前端切换收费形式或浏览器自动填充导致 keyAction 与空密钥不一致时误报"格式无效"
        String action = dto.getKeyAction() == null ? "" : dto.getKeyAction().toLowerCase();
        String oldCipher = cfg.getApiKey();
        if ("clear".equals(action)) {
            cfg.setApiKey(null);
        } else if (!isBlank(dto.getApiKey())) {
            String encrypted = crypto.encrypt(dto.getApiKey());
            if (encrypted == null) {
                throw new BusinessException("API Key 加密失败，请检查后重试");
            }
            cfg.setApiKey(encrypted);
        } else {
            cfg.setApiKey(oldCipher);
        }

        // BYOK 模式必须拥有有效密钥
        if (ApiConfigConstants.BILLING_BYOK.equals(cfg.getBillingMode()) && isBlank(cfg.getApiKey())) {
            throw new BusinessException("自带密钥（BYOK）模式需要先填写你自己的 API Key");
        }

        cfg.setUpdateTime(LocalDateTime.now());
        if (existed) {
            updateById(cfg);
        } else {
            cfg.setCreateTime(LocalDateTime.now());
            save(cfg);
        }
        operationLogService.record("配置 API 与收费形式",
                "用户 " + user.getUsername() + " 设置服务商 " + cfg.getProvider()
                        + "、收费形式 " + cfg.getBillingMode()
                        + "（" + (cfg.getApiKey() != null ? "自带密钥" : "平台通道") + "）");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reset(Long userId) {
        LoginUser user = UserContext.require();
        UserApiConfig cfg = getOrInit(userId);
        if (cfg.getId() != null) {
            removeById(cfg.getId());
        }
        operationLogService.record("恢复 API 默认配置", "用户 " + user.getUsername() + " 恢复平台默认配置");
    }

    @Override
    public BillingCheck checkBeforeCall(Long userId) {
        UserApiConfig cfg = getOrInit(userId);
        String mode = isBlank(cfg.getBillingMode()) ? ApiConfigConstants.BILLING_FREE : cfg.getBillingMode();
        BigDecimal price = cfg.getUnitPrice() == null ? ApiConfigConstants.DEFAULT_UNIT_PRICE : cfg.getUnitPrice();
        int quota = cfg.getQuota() == null ? ApiConfigConstants.DEFAULT_QUOTA : cfg.getQuota();
        int used = cfg.getUsedCount() == null ? 0 : cfg.getUsedCount();
        BigDecimal balance = cfg.getBalance() == null ? BigDecimal.ZERO : cfg.getBalance();
        boolean hasKey = !isBlank(cfg.getApiKey());
        boolean enabled = cfg.getStatus() == null || cfg.getStatus() == 1;

        switch (mode) {
            case ApiConfigConstants.BILLING_BYOK:
                if (!enabled || !hasKey) {
                    return new BillingCheck(false, "自带密钥模式尚未配置有效 API Key，请前往「API 配置中心」填写",
                            ApiConfigConstants.SOURCE_FALLBACK, BigDecimal.ZERO, false);
                }
                return new BillingCheck(true, null, ApiConfigConstants.SOURCE_BYOK, BigDecimal.ZERO, false);
            case ApiConfigConstants.BILLING_PREPAID:
                if (balance.compareTo(price) < 0) {
                    return new BillingCheck(false, "预付费余额不足（当前 ¥" + money(balance) + "，单次 ¥" + money(price)
                            + "），请充值或切换其他收费形式", ApiConfigConstants.SOURCE_FALLBACK, price, true);
                }
                return new BillingCheck(true, null, ApiConfigConstants.SOURCE_PLATFORM, price, true);
            case ApiConfigConstants.BILLING_PAY_PER_USE:
                return new BillingCheck(true, null, ApiConfigConstants.SOURCE_PLATFORM, price, true);
            case ApiConfigConstants.BILLING_FREE:
            default:
                if (used >= quota) {
                    return new BillingCheck(false, "平台免费额度已用完（" + used + "/" + quota
                            + " 次），请前往「API 配置中心」切换自带密钥或预付费/按次计费",
                            ApiConfigConstants.SOURCE_FALLBACK, BigDecimal.ZERO, true);
                }
                return new BillingCheck(true, null, ApiConfigConstants.SOURCE_PLATFORM, BigDecimal.ZERO, true);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recordCall(Long userId, String chatType, BillingCheck check, boolean success,
                           int promptTokens, int completionTokens, String message) {
        UserApiConfig cfg = getOrInit(userId);
        if (cfg.getId() == null) {
            cfg.setCreateTime(LocalDateTime.now());
            save(cfg);
        }
        // 额度不足被拦截的调用不计入已用次数，只写一条降级流水
        if (check != null && check.isAllowed()) {
            int used = (cfg.getUsedCount() == null ? 0 : cfg.getUsedCount()) + 1;
            cfg.setUsedCount(used);
        }
        cfg.setUpdateTime(LocalDateTime.now());
        BigDecimal cost = BigDecimal.ZERO;
        int charged = 0;
        if (success && check != null && check.isCharged()) {
            charged = 1;
            cost = check.getUnitPrice() == null ? BigDecimal.ZERO : check.getUnitPrice();
            if (ApiConfigConstants.BILLING_PREPAID.equals(cfg.getBillingMode())) {
                BigDecimal left = (cfg.getBalance() == null ? BigDecimal.ZERO : cfg.getBalance()).subtract(cost);
                cfg.setBalance(left.max(BigDecimal.ZERO));
            }
        }
        updateById(cfg);

        LoginUser user = UserContext.get();
        String source = success
                ? (check == null ? ApiConfigConstants.SOURCE_PLATFORM : check.getSource())
                : ApiConfigConstants.SOURCE_FALLBACK;
        AiUsageRecord rec = new AiUsageRecord()
                .setUserId(userId)
                .setUsername(user == null ? "anonymous" : user.getUsername())
                .setChatType(chatType)
                .setProvider(cfg.getProvider())
                .setModel(cfg.getModel() == null ? platformModel : cfg.getModel())
                .setBillingMode(cfg.getBillingMode())
                .setSource(source)
                .setPromptTokens(promptTokens)
                .setCompletionTokens(completionTokens)
                .setTotalTokens(promptTokens + completionTokens)
                .setCost(cost.setScale(4, RoundingMode.HALF_UP))
                .setCharged(charged)
                .setSuccess(success ? 1 : 0)
                .setMessage(message == null ? null : message.substring(0, Math.min(250, message.length())))
                .setCreateTime(LocalDateTime.now());
        usageService.record(rec);
    }

    @Override
    public String decryptKey(String cipherText) {
        return crypto.decrypt(cipherText);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal recharge(Long userId, BigDecimal amount) {
        UserApiConfig cfg = getOrInit(userId);
        if (cfg.getId() == null) {
            cfg.setCreateTime(LocalDateTime.now());
            save(cfg);
        }
        if (!ApiConfigConstants.BILLING_PREPAID.equals(cfg.getBillingMode())) {
            throw new BusinessException("仅预付费余额模式支持充值，请先在配置中心切换收费形式");
        }
        if (amount == null || amount.compareTo(new BigDecimal("1")) < 0
                || amount.compareTo(new BigDecimal("1000")) > 0) {
            throw new BusinessException("单次充值金额需在 1—1000 元之间");
        }
        BigDecimal balance = (cfg.getBalance() == null ? BigDecimal.ZERO : cfg.getBalance()).add(amount);
        cfg.setBalance(balance.setScale(2, RoundingMode.HALF_UP));
        cfg.setUpdateTime(LocalDateTime.now());
        updateById(cfg);
        LoginUser user = UserContext.require();
        operationLogService.record("API 账户充值", "用户 " + user.getUsername() + " 模拟充值 ¥" + amount);
        return cfg.getBalance();
    }

    @Override
    public Map<String, Object> testConnection(Long userId, ApiConfigDTO dto) {
        Map<String, Object> result = new LinkedHashMap<>();
        String mode = dto.getBillingMode() == null ? ApiConfigConstants.BILLING_FREE : dto.getBillingMode();
        String provider = dto.getProvider() == null ? "deepseek" : dto.getProvider();
        String action = dto.getKeyAction() == null ? "" : dto.getKeyAction().toLowerCase();

        // 解析密钥：表单新填 > 已保存密钥 > 平台默认（空的密钥框不触发 update，避免空指针）
        String plainKey;
        if ("clear".equals(action)) {
            plainKey = null;
        } else if (!isBlank(dto.getApiKey())) {
            plainKey = dto.getApiKey().trim();
        } else {
            plainKey = decryptKey(getOrInit(userId).getApiKey());
        }
        if (ApiConfigConstants.BILLING_BYOK.equals(mode) && isBlank(plainKey)) {
            result.put("success", false);
            result.put("message", "请先填写你自己的 API Key 再测试连接");
            return result;
        }
        if (isBlank(plainKey)) {
            plainKey = clientFactory.platformApiKey();
        }

        // 解析地址与模型：表单 > 服务商预设 > 平台默认
        Map<String, String> preset = ApiConfigConstants.PROVIDERS().get(provider);
        String baseUrl = !isBlank(dto.getBaseUrl()) ? dto.getBaseUrl().trim()
                : (preset != null && !isBlank(preset.get("baseUrl")) ? preset.get("baseUrl") : clientFactory.platformBaseUrl());
        String model = !isBlank(dto.getModel()) ? dto.getModel().trim()
                : (preset != null && !isBlank(preset.get("model")) ? preset.get("model") : clientFactory.platformModel());

        long start = System.currentTimeMillis();
        try {
            String answer = clientFactory.build(plainKey, baseUrl, model, "你是一个 API 连通性测试助手，请只回复：API 连接成功", false)
                    .prompt().user("请只回复：API 连接成功").call().content();
            result.put("success", true);
            result.put("message", "连接成功");
            result.put("latencyMs", System.currentTimeMillis() - start);
            result.put("model", model);
            result.put("preview", answer == null ? "" : answer.trim().substring(0, Math.min(120, answer.trim().length())));
        } catch (Exception e) {
            log.warn("API 连通性测试失败：{}", e.getMessage());
            result.put("success", false);
            result.put("latencyMs", System.currentTimeMillis() - start);
            result.put("model", model);
            String msg = e.getMessage() == null ? "无法连接服务商" : e.getMessage();
            if (msg.length() > 160) {
                msg = msg.substring(0, 160);
            }
            result.put("message", "连接失败：" + msg);
        }
        return result;
    }

    private String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String blankToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
