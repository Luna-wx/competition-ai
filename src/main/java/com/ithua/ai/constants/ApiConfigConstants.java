package com.ithua.ai.constants;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 用户 API 配置中心与收费形式常量
 *
 * @author wx
 */
public class ApiConfigConstants {

    private ApiConfigConstants() {
    }

    /** 收费形式 */
    public static final String BILLING_FREE = "FREE";
    public static final String BILLING_BYOK = "BYOK";
    public static final String BILLING_PREPAID = "PREPAID";
    public static final String BILLING_PAY_PER_USE = "PAY_PER_USE";

    /** 实际调用通道 */
    public static final String SOURCE_PLATFORM = "PLATFORM";
    public static final String SOURCE_BYOK = "BYOK";
    public static final String SOURCE_FALLBACK = "FALLBACK";

    /** 平台赠送免费额度（次） */
    public static final int DEFAULT_QUOTA = 20;

    /** 默认按次计费单价（元/次） */
    public static final BigDecimal DEFAULT_UNIT_PRICE = new BigDecimal("0.02");

    /** 服务商预设：显示名 → 默认接口地址与模型 */
    public static Map<String, Map<String, String>> PROVIDERS() {
        Map<String, Map<String, String>> map = new LinkedHashMap<>();
        map.put("deepseek", preset("DeepSeek 深度求索", "https://api.deepseek.com", "deepseek-chat"));
        map.put("openai", preset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"));
        map.put("qwen", preset("通义千问（阿里云百炼）", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-plus"));
        map.put("custom", preset("自定义 OpenAI 兼容接口", "", ""));
        return map;
    }

    /** 收费形式说明（供前端展示） */
    public static Map<String, Map<String, Object>> BILLING_MODES() {
        Map<String, Map<String, Object>> map = new LinkedHashMap<>();
        map.put(BILLING_FREE, mode("平台免费额度", "新账号赠送 20 次 AI 调用，使用平台内置模型，无需填写密钥", 0));
        map.put(BILLING_BYOK, mode("自带 API Key（BYOK）", "填写你自己的大模型密钥，直连你的服务商账户，不消耗平台额度", 1));
        map.put(BILLING_PREPAID, mode("预付费余额", "按次从账户余额中扣费，余额不足时暂停调用，可随时充值", 2));
        map.put(BILLING_PAY_PER_USE, mode("按次计费（后付费）", "先调用后累计账单，可按用量流水查看费用明细", 3));
        return map;
    }

    private static Map<String, String> preset(String label, String baseUrl, String model) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("baseUrl", baseUrl);
        m.put("model", model);
        return m;
    }

    private static Map<String, Object> mode(String label, String desc, int order) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("description", desc);
        m.put("order", order);
        return m;
    }
}
