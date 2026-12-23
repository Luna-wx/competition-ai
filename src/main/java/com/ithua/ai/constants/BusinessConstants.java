package com.ithua.ai.constants;

import java.util.List;
import java.util.Map;

/**
 * 业务常量：状态机、字典与评审权重等统一真源
 *
 * @author wx
 */
public final class BusinessConstants {

    private BusinessConstants() {
    }

    /* ---------------- 角色 ---------------- */
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_STUDENT = "STUDENT";

    /* ---------------- 竞赛 ---------------- */
    public static final List<String> COMPETITION_TYPES = List.of("创新创业竞赛", "学科专业竞赛", "科技作品竞赛", "社会实践竞赛");
    public static final List<String> COMPETITION_LEVELS = List.of("校级", "省级", "国家级");

    public static final String COMP_PREPARING = "筹备中";
    public static final String COMP_SIGNUP = "报名中";
    public static final String COMP_FULL = "已满";
    public static final String COMP_REVIEWING = "评审中";
    public static final String COMP_PUBLICITY = "已公示";
    public static final String COMP_FINISHED = "已结束";
    public static final List<String> COMPETITION_STATUS_LIST = List.of(COMP_PREPARING, COMP_SIGNUP, COMP_FULL, COMP_REVIEWING, COMP_PUBLICITY, COMP_FINISHED);
    /** 竞赛状态合法流转表：不允许越级流转 */
    public static final Map<String, List<String>> COMPETITION_FLOW = Map.of(
            COMP_PREPARING, List.of(COMP_SIGNUP, COMP_FINISHED),
            COMP_SIGNUP, List.of(COMP_FULL, COMP_REVIEWING, COMP_FINISHED),
            COMP_FULL, List.of(COMP_REVIEWING, COMP_FINISHED),
            COMP_REVIEWING, List.of(COMP_PUBLICITY, COMP_FINISHED),
            COMP_PUBLICITY, List.of(COMP_FINISHED, COMP_REVIEWING),
            COMP_FINISHED, List.of()
    );

    /* ---------------- 报名（项目） ---------------- */
    public static final String REG_PENDING = "待审查";
    public static final String REG_PASSED = "审查通过";
    public static final String REG_RETURNED = "审查退回";
    public static final String REG_REJECTED = "审查不通过";
    public static final String REG_SCORED = "已评审";
    public static final String REG_AWARDED = "获奖";
    public static final String REG_UNAWARDED = "未获奖";
    public static final List<String> REGISTRATION_STATUS_LIST = List.of(REG_PENDING, REG_PASSED, REG_RETURNED, REG_REJECTED, REG_SCORED, REG_AWARDED, REG_UNAWARDED);

    public static final List<String> PROJECT_STAGES = List.of("创意构想", "方案设计", "原型开发", "中试验证", "落地运营");
    public static final List<String> MEMBER_ROLES = List.of("项目负责人", "技术研发", "市场运营", "财务管理", "视觉设计", "资料研究");
    public static final int MIN_TEAM_SIZE = 3;
    public static final int MAX_TEAM_SIZE = 15;
    public static final int MAX_TEACHERS = 3;
    public static final int MIN_NAME_LEN = 4;
    public static final int MIN_INTRO_LEN = 80;
    public static final int MAX_RETURN_COUNT = 3;

    /* ---------------- 材料 ---------------- */
    public static final String MAT_BP = "BP";
    public static final String MAT_PPT = "PPT";
    public static final String MAT_PROOF = "PROOF";
    public static final Map<String, String> MATERIAL_TYPE_NAMES = Map.of(MAT_BP, "商业计划书", MAT_PPT, "参赛PPT", MAT_PROOF, "佐证材料");
    public static final List<String> MATERIAL_TYPES = List.of(MAT_BP, MAT_PPT, MAT_PROOF);
    public static final List<String> BP_EXTENSIONS = List.of("doc", "docx");
    public static final List<String> PPT_EXTENSIONS = List.of("pdf");
    public static final List<String> PROOF_EXTENSIONS = List.of("pdf", "doc", "docx", "jpg", "jpeg", "png", "zip");
    public static final String MATERIAL_SUBMITTED = "已提交";
    public static final String MATERIAL_REVIEWED = "已审核";
    public static final String MATERIAL_NEED_FIX = "需补正";

    /* ---------------- 形式审查 / 查重 ---------------- */
    public static final String REVIEW_PASS = "通过";
    public static final String REVIEW_RETURN = "退回补正";
    public static final String REVIEW_REJECT = "不通过";
    public static final double DUP_HIGH = 0.85;
    public static final double DUP_MID = 0.70;
    public static final String DUP_HIGH_TEXT = "高度疑似重复";
    public static final String DUP_MID_TEXT = "需人工复核";
    public static final String DUP_NONE_TEXT = "未发现重复";

    /* ---------------- 专家 / 指派 ---------------- */
    public static final String EXPERT_AVAILABLE = "可用";
    public static final String EXPERT_AVOIDING = "回避中";
    public static final String EXPERT_DISABLED = "停用";
    public static final int DEFAULT_EXPERTS_PER_PROJECT = 3;
    public static final int MAX_EXPERTS_PER_PROJECT = 5;

    public static final String ASSIGN_ASSIGNED = "已指派";
    public static final String ASSIGN_ACCEPTED = "已接受";
    public static final String ASSIGN_SUBMITTED = "已提交";
    public static final String ASSIGN_RETURNED = "已退回";

    /* ---------------- 评分 / 成绩 ---------------- */
    /** 五维评审要素与权重（顺序固定，权重之和为 100） */
    public static final double W_INNOVATION = 0.25;
    public static final double W_COMMERCIAL = 0.20;
    public static final double W_TEAM = 0.15;
    public static final double W_SOCIAL = 0.20;
    public static final double W_PRESENTATION = 0.20;
    public static final int MIN_EXPERTS_FOR_RESULT = 3;
    public static final int MIN_EXPERTS_FOR_TRIM = 5;
    public static final double CONSISTENCY_THRESHOLD = 20.0;
    public static final String GRADE_FIRST = "一等奖";
    public static final String GRADE_SECOND = "二等奖";
    public static final String GRADE_THIRD = "三等奖";
    public static final String GRADE_NONE = "未获奖";
    public static final List<String> AWARD_LEVELS = List.of(GRADE_FIRST, GRADE_SECOND, GRADE_THIRD, GRADE_NONE);

    /* ---------------- 复核 ---------------- */
    public static final String APPEAL_PENDING = "待处理";
    public static final String APPEAL_ACCEPTED = "已受理";
    public static final String APPEAL_REJECTED = "已驳回";

    /* ---------------- 成果 / 转化 ---------------- */
    public static final List<String> ACHIEVEMENT_TYPES = List.of("专利", "软件著作权", "学术论文", "竞赛获奖", "工商注册", "融资", "产品原型");
    public static final String ACHIEVEMENT_REGISTERED = "已登记";
    public static final String ACHIEVEMENT_VERIFIED = "已核验";
    public static final String ACHIEVEMENT_VOID = "已作废";
    public static final List<String> TRANSFORM_MODES = List.of("技术许可", "技术转让", "作价入股", "技术咨询", "联合开发");
    public static final String TRANSFORM_NOT_STARTED = "未启动";
    public static final String TRANSFORM_WAITING = "待对接";
    public static final String TRANSFORM_TALKING = "洽谈中";
    public static final String TRANSFORM_SIGNED = "已签约";
    public static final String TRANSFORM_LANDED = "已落地";
    public static final String TRANSFORM_TERMINATED = "已终止";
    public static final List<String> TRANSFORM_STAGES = List.of(TRANSFORM_NOT_STARTED, TRANSFORM_WAITING, TRANSFORM_TALKING, TRANSFORM_SIGNED, TRANSFORM_LANDED, TRANSFORM_TERMINATED);
    public static final Map<String, List<String>> TRANSFORM_FLOW = Map.of(
            TRANSFORM_NOT_STARTED, List.of(TRANSFORM_WAITING, TRANSFORM_TERMINATED),
            TRANSFORM_WAITING, List.of(TRANSFORM_TALKING, TRANSFORM_TERMINATED),
            TRANSFORM_TALKING, List.of(TRANSFORM_SIGNED, TRANSFORM_TERMINATED),
            TRANSFORM_SIGNED, List.of(TRANSFORM_LANDED, TRANSFORM_TERMINATED),
            TRANSFORM_LANDED, List.of(),
            TRANSFORM_TERMINATED, List.of()
    );

    public static final List<String> COLLEGES = List.of(
            "计算机与人工智能学院", "机械与能源工程学院", "生物与医药学院", "经济与管理学院",
            "艺术与传媒学院", "材料科学与工程学院", "创新创业学院", "基础教学部");
}
