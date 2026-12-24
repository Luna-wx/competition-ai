package com.ithua.ai.service.impl;

import com.ithua.ai.config.DynamicChatClientFactory;
import com.ithua.ai.constants.ApiConfigConstants;
import com.ithua.ai.constants.SystemConstants;
import com.ithua.ai.entity.dto.PolishDTO;
import com.ithua.ai.entity.dto.ProposalDTO;
import com.ithua.ai.entity.dto.QaDTO;
import com.ithua.ai.entity.dto.RoadshowDTO;
import com.ithua.ai.entity.po.AiKnowledge;
import com.ithua.ai.entity.po.UserApiConfig;
import com.ithua.ai.entity.vo.AiAnswerVO;
import com.ithua.ai.entity.vo.BillingCheck;
import com.ithua.ai.entity.vo.LoginUser;
import com.ithua.ai.entity.vo.MessageVO;
import com.ithua.ai.repository.ChatHistoryRepository;
import com.ithua.ai.service.IAiChatLogService;
import com.ithua.ai.service.IAiKnowledgeService;
import com.ithua.ai.service.IAiService;
import com.ithua.ai.service.IUserApiConfigService;
import com.ithua.ai.util.UserContext;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Spring AI 智能服务实现
 * <p>
 * 设计说明：
 * 1. 问答链路：知识库检索（RAG-lite）→ 拼接当前用户信息与问题 → ChatClient 携带会话记忆与业务工具（CompetitionTools）
 *    → 大模型自主决定是否 Function Calling 查询竞赛/报名/材料/成绩实时数据 → 生成回答；
 * 2. 润色 / 申报书 / 路演三条链路分别使用独立的系统提示词与 ChatClient，保证输出格式稳定；
 * 3. 每条链路统一经过「用户 API 配置中心」：按用户收费形式校验额度/余额并决定调用通道
 *    （平台默认通道 / 用户自带密钥 BYOK 通道），调用后扣减额度并记录 tokens 与费用流水；
 * 4. 所有调用都有本地降级：额度不足、密钥无效或大模型不可用时自动切换为知识库或模板回复，保证系统可用；
 * 5. 每次调用写入 ai_chat_log 便于管理员审计与统计。
 *
 * @author wx
 * @since 2026-12-23
 */
@Slf4j
@Service
public class AiServiceImpl implements IAiService {

    /** 竞赛智能问答 ChatClient（系统提示词 + 会话记忆 + 业务工具） */
    @Resource(name = "chatClient")
    private ChatClient qaClient;

    /** 竞赛通知润色 ChatClient */
    @Resource(name = "polishChatClient")
    private ChatClient polishClient;

    /** 申报书辅助建议 ChatClient */
    @Resource(name = "proposalChatClient")
    private ChatClient proposalClient;

    /** 路演提示词辅助 ChatClient */
    @Resource(name = "roadshowChatClient")
    private ChatClient roadshowClient;

    @Resource
    private ChatMemory chatMemory;

    @Resource
    private ChatHistoryRepository chatHistoryRepository;

    @Resource
    private IAiKnowledgeService knowledgeService;

    @Resource
    private IAiChatLogService chatLogService;

    @Resource
    private IUserApiConfigService userApiConfigService;

    @Resource
    private DynamicChatClientFactory clientFactory;

    @Override
    public AiAnswerVO qa(QaDTO dto) {
        LoginUser user = UserContext.require();
        String question = dto.getQuestion().trim();
        // 会话ID按用户隔离，防止不同用户共享上下文
        String rawChatId = dto.getChatId() == null ? "" : dto.getChatId().trim();
        String chatId = "qa-" + user.getUserId() + "-"
                + (rawChatId.isEmpty() ? UUID.randomUUID().toString().substring(0, 8) : rawChatId.replaceAll("[^A-Za-z0-9_\\-]", ""));
        // 1. 知识库检索增强：根据问题召回最相关的制度知识
        List<AiKnowledge> knowledgeList = knowledgeService.retrieveForQuestion(question, 3);
        // 2. 组装用户消息：当前用户信息 + 知识库资料 + 用户问题
        StringBuilder prompt = new StringBuilder();
        prompt.append("【当前登录用户】姓名：").append(nvl(user.getRealName()))
                .append("，账号：").append(nvl(user.getUsername()))
                .append("，角色：").append(user.isAdmin() ? "管理员" : "学生").append("\n");
        if (!knowledgeList.isEmpty()) {
            prompt.append("【知识库资料】\n");
            for (int i = 0; i < knowledgeList.size(); i++) {
                AiKnowledge k = knowledgeList.get(i);
                prompt.append(i + 1).append(". ").append(nvl(k.getTitle())).append("：").append(nvl(k.getContent())).append("\n");
            }
        }
        prompt.append("【用户问题】").append(question);

        // 3. 经用户配置中心校验额度/通道后调用大模型
        ModelCall call = callModel("qa", SystemConstants.QA_SYSTEM_PROMPT, prompt.toString(), chatId, true);
        String content;
        boolean fallback = false;
        if (call.success) {
            content = call.content;
        } else {
            content = prefixLimit(call) + fallbackQa(question, knowledgeList);
            fallback = true;
            log.warn("智能问答调用大模型失败/受限，切换本地知识库降级回复：{}", call.error);
        }
        // 4. 会话历史索引（复用课程框架仓库）与对话记录落库
        chatHistoryRepository.save("qa", chatId);
        chatLogService.log("qa", question, content);
        AiAnswerVO vo = new AiAnswerVO();
        vo.setType("qa");
        vo.setContent(content);
        vo.setFallback(fallback);
        vo.setTip(chatId);
        return vo;
    }

    @Override
    public AiAnswerVO polish(PolishDTO dto) {
        String content = dto.getContent().trim();
        String prompt = "【竞赛名称】" + (isBlank(dto.getCompetitionName()) ? "未提供" : dto.getCompetitionName().trim())
                + "\n【通知草稿】\n" + content + "\n\n请在不改变事实信息的前提下，按系统要求的结构润色为正式竞赛通知。";
        ModelCall call = callModel("polish", SystemConstants.POLISH_SYSTEM_PROMPT, prompt, null, false);
        String answer;
        boolean fallback = false;
        if (call.success) {
            answer = call.content;
        } else {
            answer = prefixLimit(call) + fallbackPolish(dto);
            fallback = true;
            log.warn("通知润色调用大模型失败/受限，切换本地模板降级：{}", call.error);
        }
        chatLogService.log("polish", content, answer);
        AiAnswerVO vo = new AiAnswerVO();
        vo.setType("polish");
        vo.setContent(answer);
        vo.setFallback(fallback);
        vo.setTip(fallback ? SystemConstants.FALLBACK_TIP : "已生成润色通知，请核对【待补充】项后使用");
        return vo;
    }

    @Override
    public AiAnswerVO proposal(ProposalDTO dto) {
        String prompt = "【竞赛名称】" + nvl(dto.getCompetitionName())
                + "\n【项目名称】" + dto.getProjectName().trim()
                + "\n【项目简介】" + dto.getIntro().trim()
                + "\n【已有亮点】" + nvl(dto.getHighlights())
                + "\n\n请按系统要求输出申报书优化建议。";
        ModelCall call = callModel("proposal", SystemConstants.PROPOSAL_SYSTEM_PROMPT, prompt, null, false);
        String answer;
        boolean fallback = false;
        if (call.success) {
            answer = call.content;
        } else {
            answer = prefixLimit(call) + fallbackProposal(dto);
            fallback = true;
            log.warn("申报书建议调用大模型失败/受限，切换本地模板降级：{}", call.error);
        }
        chatLogService.log("proposal", "项目：" + dto.getProjectName().trim() + "\n" + dto.getIntro().trim(), answer);
        AiAnswerVO vo = new AiAnswerVO();
        vo.setType("proposal");
        vo.setContent(answer);
        vo.setFallback(fallback);
        vo.setTip(fallback ? SystemConstants.FALLBACK_TIP : "建议已生成，请结合项目实际情况补充数据");
        return vo;
    }

    @Override
    public AiAnswerVO roadshow(RoadshowDTO dto) {
        String prompt = "【竞赛名称】" + nvl(dto.getCompetitionName())
                + "\n【项目名称】" + dto.getProjectName().trim()
                + "\n【项目阶段】" + nvl(dto.getStage())
                + "\n【项目简介】" + dto.getIntro().trim()
                + "\n\n请按系统要求输出 5—6 分钟路演提示词方案。";
        ModelCall call = callModel("roadshow", SystemConstants.ROADSHOW_SYSTEM_PROMPT, prompt, null, false);
        String answer;
        boolean fallback = false;
        if (call.success) {
            answer = call.content;
        } else {
            answer = prefixLimit(call) + fallbackRoadshow(dto);
            fallback = true;
            log.warn("路演提示词调用大模型失败/受限，切换本地模板降级：{}", call.error);
        }
        chatLogService.log("roadshow", "项目：" + dto.getProjectName().trim() + "\n" + dto.getIntro().trim(), answer);
        AiAnswerVO vo = new AiAnswerVO();
        vo.setType("roadshow");
        vo.setContent(answer);
        vo.setFallback(fallback);
        vo.setTip(fallback ? SystemConstants.FALLBACK_TIP : "路演提示词已生成，请按提示词演练并填入真实数据");
        return vo;
    }

    @Override
    public List<MessageVO> memory(String chatId) {
        if (isBlank(chatId)) {
            return List.of();
        }
        // 仅允许读取本人会话
        LoginUser user = UserContext.require();
        if (!chatId.startsWith("qa-" + user.getUserId() + "-")) {
            return List.of();
        }
        return chatMemory.get(chatId).stream().map(MessageVO::new).toList();
    }

    @Override
    public List<String> chatIds(String type) {
        return chatHistoryRepository.getChatIds(isBlank(type) ? "qa" : type);
    }

    /* ---------------- 用户配置驱动的统一调用入口 ---------------- */

    /**
     * 按当前登录用户的 API 配置与收费形式调用大模型，并计入用量与计费流水
     */
    private ModelCall callModel(String kind, String systemPrompt, String userPrompt, String chatId, boolean withMemory) {
        LoginUser user = UserContext.require();
        Long uid = user.getUserId();
        BillingCheck check = userApiConfigService.checkBeforeCall(uid);
        if (!check.isAllowed()) {
            userApiConfigService.recordCall(uid, kind, check, false, 0, 0, check.getMessage());
            return new ModelCall(null, 0, 0, check, false, check.getMessage());
        }
        ChatClient client = resolveClient(kind, uid, check, systemPrompt, withMemory);
        try {
            ChatResponse response;
            if (withMemory && chatId != null) {
                response = client.prompt()
                        .user(userPrompt)
                        .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, chatId))
                        .call().chatResponse();
            } else {
                response = client.prompt().user(userPrompt).call().chatResponse();
            }
            String content = response == null || response.getResult() == null
                    ? null : response.getResult().getOutput().getText();
            int promptTokens = 0;
            int completionTokens = 0;
            Usage usage = response == null || response.getMetadata() == null ? null : response.getMetadata().getUsage();
            if (usage != null) {
                promptTokens = usage.getPromptTokens() == null ? 0 : usage.getPromptTokens();
                completionTokens = usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens();
            }
            if (content == null || content.isBlank()) {
                throw new IllegalStateException("大模型返回内容为空");
            }
            userApiConfigService.recordCall(uid, kind, check, true, promptTokens, completionTokens, null);
            return new ModelCall(content, promptTokens, completionTokens, check, true, null);
        } catch (Exception e) {
            log.warn("[{}] 大模型调用失败，切换本地降级：{}", kind, e.getMessage());
            userApiConfigService.recordCall(uid, kind, check, false, 0, 0, e.getMessage());
            return new ModelCall(null, 0, 0, check, false, e.getMessage());
        }
    }

    /**
     * 根据收费形式决定通道：BYOK 走用户自带密钥动态客户端，其余走平台预置 ChatClient
     */
    private ChatClient resolveClient(String kind, Long uid, BillingCheck check, String systemPrompt, boolean withMemory) {
        if (ApiConfigConstants.SOURCE_BYOK.equals(check.getSource())) {
            UserApiConfig cfg = userApiConfigService.getOrInit(uid);
            String plainKey = userApiConfigService.decryptKey(cfg.getApiKey());
            Map<String, String> preset = ApiConfigConstants.PROVIDERS().get(cfg.getProvider());
            String baseUrl = isNotBlank(cfg.getBaseUrl()) ? cfg.getBaseUrl()
                    : (preset == null ? null : preset.get("baseUrl"));
            String model = isNotBlank(cfg.getModel()) ? cfg.getModel()
                    : (preset == null ? null : preset.get("model"));
            return clientFactory.build(plainKey, baseUrl, model, systemPrompt, withMemory);
        }
        return switch (kind) {
            case "polish" -> polishClient;
            case "proposal" -> proposalClient;
            case "roadshow" -> roadshowClient;
            default -> qaClient;
        };
    }

    /** 额度/余额不足时在降级内容前追加醒目提示 */
    private String prefixLimit(ModelCall call) {
        if (call.error != null && (call.error.contains("额度") || call.error.contains("余额") || call.error.contains("API Key"))) {
            return "> " + call.error + "\n\n";
        }
        return "";
    }

    private record ModelCall(String content, int promptTokens, int completionTokens,
                             BillingCheck check, boolean success, String error) {
    }

    /* ---------------- 本地降级模板 ---------------- */

    private String fallbackQa(String question, List<AiKnowledge> knowledgeList) {
        StringBuilder sb = new StringBuilder();
        sb.append("> ").append(SystemConstants.FALLBACK_TIP).append("\n\n");
        if (!knowledgeList.isEmpty()) {
            sb.append("根据系统知识库，为你找到以下相关规定：\n\n");
            for (AiKnowledge k : knowledgeList) {
                sb.append("### ").append(nvl(k.getTitle())).append("\n").append(nvl(k.getContent())).append("\n\n");
            }
            sb.append("如需查询本人报名、材料或成绩等实时数据，请稍后重试智能问答，或前往对应功能页面查看。");
        } else {
            sb.append("暂时无法连接大模型服务，且知识库中未检索到与“").append(question).append("”直接相关的内容。\n\n");
            sb.append("建议：\n1. 稍后重试本问题；\n2. 前往“竞赛报名 / 我的材料 / 成长历程”等页面查看实时数据；\n3. 联系竞赛管理员咨询。");
        }
        return sb.toString();
    }

    private String fallbackPolish(PolishDTO dto) {
        String title = isBlank(dto.getCompetitionName()) ? "【待补充：竞赛名称】" : dto.getCompetitionName().trim();
        return "> " + SystemConstants.FALLBACK_TIP + "\n\n"
                + "# 关于举办" + title + "的通知\n\n"
                + "各位老师、同学：\n\n"
                + "为进一步激发学生创新精神，提升实践能力，现组织开展" + title + "，有关事项通知如下：\n\n"
                + "## 一、竞赛背景与主题\n" + dto.getContent().trim() + "\n\n"
                + "## 二、参赛对象与要求\n【待补充：参赛对象、团队人数与指导教师要求】\n\n"
                + "## 三、赛程安排\n【待补充：报名时间、材料提交截止时间、评审时间】\n\n"
                + "## 四、报名与材料提交方式\n【待补充：报名方式、提交材料清单与提交入口】\n\n"
                + "## 五、注意事项\n1. 请在规定时间内完成报名与材料提交，逾期不再受理；\n2. 参赛材料须真实有效，严禁抄袭。\n\n"
                + "【待补充：主办单位、联系人及联系方式】\n";
    }

    private String fallbackProposal(ProposalDTO dto) {
        return "> " + SystemConstants.FALLBACK_TIP + "\n\n"
                + "## 一、项目定位与一句话介绍\n- 版本一：" + dto.getProjectName().trim() + "——【待补充：面向谁、解决什么问题、用什么方式】\n"
                + "- 版本二：面向【待补充：目标用户】的" + dto.getProjectName().trim() + "，通过【待补充：核心手段】实现【待补充：核心价值】\n\n"
                + "## 二、创新点提炼\n1. 【待补充：技术创新点，建议量化指标】\n2. 【待补充：模式或应用创新点】\n3. 【待补充：与现有方案的差异化对比】\n\n"
                + "## 三、商业模式与可行性建议\n结合项目简介“" + abbreviate(dto.getIntro().trim(), 60) + "”，建议明确付费方、收入来源与成本结构。【待补充：定价与收入来源】\n\n"
                + "## 四、社会价值与实践亮点\n【待补充：带动就业、服务对象、社会效益数据】\n\n"
                + "## 五、风险与应对\n- 技术风险：【待补充：应对方案】\n- 市场风险：【待补充：应对方案】\n- 合规风险：注意数据安全与知识产权保护\n\n"
                + "## 六、下一步修改清单\n1. 补充项目背景与痛点数据；\n2. 量化创新点与对比优势；\n3. 完善商业模式画布；\n4. 补充团队分工与已有成果；\n5. 按竞赛申报书模板校对格式。\n";
    }

    private String fallbackRoadshow(RoadshowDTO dto) {
        return "> " + SystemConstants.FALLBACK_TIP + "\n\n"
                + "## 一、路演结构（5—6 分钟）\n开场 30 秒 → 痛点 40 秒 → 方案 60 秒 → 技术与创新 60 秒 → 商业模式 50 秒 → 团队 30 秒 → 规划与收尾 40 秒\n\n"
                + "## 二、开场 30 秒钩子\n- 版本一：大家好，我们是「" + dto.getProjectName().trim() + "」。今天用 5 分钟回答一个问题：【待补充：核心问题】。\n"
                + "- 版本二：在【待补充：场景】中，很多人正在遭遇【待补充：痛点】。我们的答案是「" + dto.getProjectName().trim() + "」。\n\n"
                + "## 三、逐页讲解要点\n- 封面：项目名称 + 一句话定位 + 团队/学校；\n- 痛点：【待补充：用户痛点与数据】；\n- 方案：项目简介——“" + abbreviate(dto.getIntro().trim(), 60) + "”；\n"
                + "- 技术与创新：【待补充：核心技术、专利或原型进度（当前阶段：" + (isBlank(dto.getStage()) ? "【待补充】" : dto.getStage()) + "）】；\n"
                + "- 商业模式：【待补充：客户、收入来源、成本结构】；\n- 团队：按“技术 + 市场 + 运营”分工介绍；\n- 规划：【待补充：未来 6—12 个月里程碑】。\n\n"
                + "## 四、预设评委提问与回答提示\n1. 与现有方案相比优势在哪？→ 用【填入数据】对比说明；\n2. 技术壁垒是什么？→ 专利/算法/数据积累；\n3. 如何盈利？→ 说明付费方与单价；\n4. 落地进展如何？→ 试点单位与用户反馈；\n5. 团队能否持续？→ 分工与指导教师支持。\n\n"
                + "## 五、现场表达提示\n语速稳定在每分钟 220 字左右，每页只讲一个重点；结尾用一句话复述价值，并明确“以上是我们的项目，谢谢各位评委”。\n";
    }

    private String abbreviate(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max) + "……";
    }

    private String nvl(String text) {
        return text == null ? "" : text;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private boolean isNotBlank(String text) {
        return text != null && !text.isBlank();
    }
}
