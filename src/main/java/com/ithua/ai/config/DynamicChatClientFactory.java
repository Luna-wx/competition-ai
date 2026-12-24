package com.ithua.ai.config;

import com.ithua.ai.tools.CompetitionTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 动态 ChatClient 工厂：按用户自带密钥（BYOK）或测试请求构建独立的 OpenAI 兼容客户端
 * <p>
 * 不改动 Spring AI 自动配置与课程框架中已定义的平台级 ChatClient，
 * 仅在用户选择自带密钥时按需构造，保证多用户密钥互不干扰。
 *
 * @author wx
 */
@Component
public class DynamicChatClientFactory {

    @Value("${spring.ai.openai.base-url:https://api.deepseek.com}")
    private String platformBaseUrl;

    @Value("${spring.ai.openai.api-key:}")
    private String platformApiKey;

    @Value("${spring.ai.openai.chat.options.model:deepseek-chat}")
    private String platformModel;

    private final ChatMemory chatMemory;
    private final CompetitionTools competitionTools;

    public DynamicChatClientFactory(ChatMemory chatMemory, CompetitionTools competitionTools) {
        this.chatMemory = chatMemory;
        this.competitionTools = competitionTools;
    }

    /** 平台默认接口地址 */
    public String platformBaseUrl() {
        return platformBaseUrl;
    }

    /** 平台默认模型 */
    public String platformModel() {
        return platformModel;
    }

    /** 平台默认密钥（仅用于服务端调用，绝不外泄） */
    public String platformApiKey() {
        return platformApiKey;
    }

    /**
     * 构建独立 ChatClient
     *
     * @param apiKey       明文密钥（为空时回退平台密钥）
     * @param baseUrl      接口地址（为空时回退平台地址）
     * @param model        模型名称（为空时回退平台模型）
     * @param systemPrompt 系统提示词
     * @param withMemory   是否挂载会话记忆与业务工具（问答链路）
     */
    public ChatClient build(String apiKey, String baseUrl, String model, String systemPrompt, boolean withMemory) {
        String key = isBlank(apiKey) ? platformApiKey : apiKey.trim();
        String url = isBlank(baseUrl) ? platformBaseUrl : baseUrl.trim();
        String mdl = isBlank(model) ? platformModel : model.trim();
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(url)
                .apiKey(key)
                .build();
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder()
                        .model(mdl)
                        .temperature(0.7)
                        .build())
                .build();
        ChatClient.Builder builder = ChatClient.builder(chatModel)
                .defaultSystem(systemPrompt)
                .defaultAdvisors(new SimpleLoggerAdvisor());
        if (withMemory) {
            builder.defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                    .defaultTools(competitionTools);
        }
        return builder.build();
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
