package com.ithua.ai.config;

import com.ithua.ai.constants.SystemConstants;
import com.ithua.ai.tools.CompetitionTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Spring AI 配置：统一封装 ChatClient、会话记忆与工具调用
 * <p>
 * 说明：
 * 1. 所有大模型能力统一通过 Spring AI 的 ChatClient 调用，不出现零散的 HTTP 直连；
 * 2. 智能问答使用 MessageChatMemoryAdvisor 实现多轮会话记忆，并挂载竞赛业务工具（Function Calling）；
 * 3. 通知润色、申报书建议、路演提示词各使用独立的系统提示词与 ChatClient，互不干扰。
 *
 * @author wx
 */
@Configuration
public class CommonConfiguration {

    /**
     * 会话记忆：基于内存的消息窗口，保留最近 30 条消息
     */
    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(30)
                .build();
    }

    /**
     * 竞赛智能问答 ChatClient：系统提示词 + 日志 Advisor + 会话记忆 + 业务工具
     */
    @Bean
    @Primary
    public ChatClient chatClient(OpenAiChatModel model, ChatMemory chatMemory, CompetitionTools competitionTools) {
        return ChatClient.builder(model)
                .defaultSystem(SystemConstants.QA_SYSTEM_PROMPT)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(),
                        MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(competitionTools)
                .build();
    }

    /**
     * 竞赛通知润色 ChatClient
     */
    @Bean
    public ChatClient polishChatClient(OpenAiChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem(SystemConstants.POLISH_SYSTEM_PROMPT)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    /**
     * 申报书辅助建议 ChatClient
     */
    @Bean
    public ChatClient proposalChatClient(OpenAiChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem(SystemConstants.PROPOSAL_SYSTEM_PROMPT)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    /**
     * 路演提示词辅助 ChatClient
     */
    @Bean
    public ChatClient roadshowChatClient(OpenAiChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem(SystemConstants.ROADSHOW_SYSTEM_PROMPT)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
