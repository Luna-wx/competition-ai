package com.ithua.ai.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.ithua.ai.entity.dto.ApiConfigDTO;
import com.ithua.ai.entity.po.UserApiConfig;
import com.ithua.ai.entity.vo.ApiConfigVO;
import com.ithua.ai.entity.vo.BillingCheck;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 用户 API 配置与收费形式服务接口
 *
 * @author wx
 */
public interface IUserApiConfigService extends IService<UserApiConfig> {

    /** 获取用户配置（无记录时返回未落库的默认 FREE 配置对象） */
    UserApiConfig getOrInit(Long userId);

    /** 组装前端展示对象（密钥脱敏 + 用量统计 + 平台默认信息） */
    ApiConfigVO getVO(Long userId);

    /** 保存或更新用户配置 */
    void save(Long userId, ApiConfigDTO dto);

    /** 恢复默认（删除用户自定义配置） */
    void reset(Long userId);

    /** 调用前校验收费形式、额度与余额，并决定实际通道 */
    BillingCheck checkBeforeCall(Long userId);

    /** 调用后扣减额度/余额并写入用量流水 */
    void recordCall(Long userId, String chatType, BillingCheck check, boolean success,
                    int promptTokens, int completionTokens, String message);

    /** 解密用户密钥明文（供动态构建 ChatClient 使用） */
    String decryptKey(String cipherText);

    /** 模拟充值（预付费模式，演示用） */
    BigDecimal recharge(Long userId, BigDecimal amount);

    /** 测试用户所填 API 配置连通性（不落库） */
    Map<String, Object> testConnection(Long userId, ApiConfigDTO dto);
}
