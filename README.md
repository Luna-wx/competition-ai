# 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统的设计与实现

> 课程：智能软件开发（SKC5043）期末作品设计
> 作者：wx
> 版本：V1.0

## 一、项目简介

本项目在原有「高校双创竞赛评审与项目成果库管理系统」业务基础上，严格沿用课程 `stutest05` 框架的包结构（`com.ithua.ai.*`）、统一返回封装、全局异常处理、登录拦截与注释规范，升级为可独立运行的 B/S 架构 Web 系统。系统面向高校学科竞赛"竞赛发布 → 报名组织 → 材料提交 → 形式审查与查重 → 专家指派 → 在线评分 → 成绩合成与公示 → 成果登记与转化 → 成长历程"全流程，并以 **Spring AI** 接入 DeepSeek 大模型，提供竞赛智能问答（Function Calling 工具调用 + 多轮会话记忆）、通知智能润色、申报书辅助建议、路演提示词辅助四大智能能力，同时支持本地知识库管理与 AI 调用日志审计。

- 前端：原生 HTML / CSS / JavaScript 单页应用（Hash 路由，无外部 CDN，随 JAR 一起分发；支持浅色/深色主题与自定义背景）
- 后端：Spring Boot 3.5.9 + Spring AI 1.0.1 + MyBatis-Plus 3.5.18
- 数据库：MySQL 8（默认），同时提供 H2 文件库预览模式（`preview` profile）用于无 MySQL 环境快速验收

## 二、运行环境与依赖版本

| 项目 | 版本 / 说明 |
| --- | --- |
| JDK | Java 17（`<java.version>17</java.version>`） |
| 构建工具 | Apache Maven 3.9.x（命令行直接 `mvn` 即可） |
| Spring Boot | 3.5.9（`spring-boot-starter-parent`） |
| Spring AI | 1.0.1（`spring-ai-bom` 管理，`spring-ai-starter-model-openai`、`spring-ai-starter-model-ollama`） |
| MyBatis-Plus | 3.5.18（`mybatis-plus-spring-boot3-starter` + `mybatis-plus-jsqlparser`） |
| MySQL 驱动 | `mysql-connector-j`（随 Spring Boot 版本管理） |
| H2 | 预览模式内嵌文件数据库（随 Spring Boot 版本管理，仅 `preview` profile 启用） |
| Lombok | 随 Spring Boot 版本管理（`optional`） |
| 参数校验 | `spring-boot-starter-validation` |
| 前端 | 原生 HTML5 + CSS3 + JavaScript（ES5/ES6 语法，无构建工具） |

完整依赖清单见 `pom.xml`。

## 三、配置修改位置（重要）

所有核心配置集中在 **`src/main/resources/application.yaml`**：

### 3.1 数据库配置修改位置

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    # 数据库配置修改位置：只需修改下面的数据库名、账号与密码
    url: jdbc:mysql://localhost:3306/competition_manager?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true&allowMultiQueries=true
    username: root
    password: 123456
```

- 修改 `url` 中的主机/端口/库名，修改 `username`、`password` 为本机 MySQL 账号口令即可；
- `createDatabaseIfNotExist=true` 会在首次启动时自动创建 `competition_manager` 库；
- 首次启动时 `spring.sql.init`（`mode: always`）会自动执行 `classpath:sql/schema.sql` 建表与 `classpath:sql/data.sql` 写入演示数据，脚本幂等可重复执行；
- 也可手工导入完整脚本 **`sql/学科竞赛管理系统.sql`**（含 `CREATE DATABASE`、19 张表建表语句与 `INSERT IGNORE` 测试数据）。

### 3.2 Spring AI 密钥配置位置

```yaml
spring:
  ai:
    openai:
      # Spring AI 密钥配置位置：base-url 与 api-key（真实密钥不写入仓库）
      base-url: https://api.deepseek.com
      api-key: ${DEEPSEEK_API_KEY:sk-please-set-your-api-key}
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7
    ollama:
      # 课程框架预留的本地模型配置，未启动 Ollama 时不影响 OpenAI/DeepSeek 通道
      base-url: http://localhost:11434
      chat:
        options:
          model: qwen2.5:7b
```

- **本地运行**：把真实密钥写入项目根目录 `config/ai-secret.yaml`（已加入 `.gitignore`，不会提交到仓库），由 `application.yaml` 的 `spring.config.import: optional:file:./config/ai-secret.yaml` 自动加载：
  ```yaml
  spring:
    ai:
      openai:
        api-key: sk-你的真实密钥
  ```
- **云端部署**：在平台环境变量中配置 `DEEPSEEK_API_KEY`（如 Render 控制台的 Environment），无需改动代码；
- 也可直接替换 `application.yaml` 中 `api-key` 的默认值（仅本地临时调试、不要提交到仓库）；
- `base-url` 为 OpenAI 兼容接口地址，可替换为其他兼容服务；`model` 为对话模型名（默认 `deepseek-chat`）；
- 未配置密钥或网络不可达时，AI 接口自动降级为本地规则模板（返回体 `fallback=true`，界面显示"本地备用模板"徽标），系统其余功能不受影响。

### 3.3 其他配置

| 配置项 | 位置 | 说明 |
| --- | --- | --- |
| 服务端口 | `application.yaml` → `server.port` | 默认 `8080`，被占用时可改端口或启动加 `--server.port=18080` |
| 上传大小限制 | `spring.servlet.multipart.max-file-size` | 单文件 50MB、单请求 60MB（与前端上传校验一致） |
| 上传存储目录 | `application.yaml` → `app.upload-dir` | 默认 `./uploads`（相对启动目录）；材料存 `uploads/materials/{竞赛ID}/{报名ID}/`，演示样例在 `uploads/demo/` |
| 用户密钥加密口令 | `application.yaml` → `app.api-key-secret` | AES 加密用户配置中心保存的 API Key（默认 `wx-competition-ai-secret-2026`，生产环境建议用环境变量 `API_KEY_SECRET` 覆盖） |

## 四、启动与运行方式

### 4.1 方式一：MySQL 正式模式（默认，推荐提交使用）

1. 确认本机已安装并启动 MySQL 8，按 3.1 修改数据库账号口令；
2. 在项目根目录 `stutest06` 执行以下任一方式：

```bash
# 方式 A：Maven 直接运行
mvn spring-boot:run

# 方式 B：打包后运行（已提供打包产物 target/stutest06-0.0.1-SNAPSHOT.jar）
mvn -DskipTests package
java -jar target/stutest06-0.0.1-SNAPSHOT.jar

# 方式 C：IntelliJ IDEA 打开 stutest06，运行主类 com.ithua.ai.Stutest06Application
```

3. 浏览器访问 `http://localhost:8080`（端口被占用时：`java -jar target/stutest06-0.0.1-SNAPSHOT.jar --server.port=18080`）。

> 也可先手工执行 `sql/学科竞赛管理系统.sql` 建库建表并导入演示数据，再启动服务。

### 4.2 方式二：免 MySQL 预览模式（快速验收）

```bash
java -jar target/stutest06-0.0.1-SNAPSHOT.jar --spring.profiles.active=preview --server.port=18080
```

- 使用 H2 文件库 `./data/competition_preview.mv.db`（MySQL 兼容模式），首次启动自动建表并写入同一套演示数据；
- 仅用于无 MySQL 环境演示，正式运行与评阅请使用默认 `application.yaml`（MySQL 8）。

### 4.3 默认账号

| 角色 | 账号 | 初始口令 | 说明 |
| --- | --- | --- | --- |
| 系统管理员 | `admin` | `Aa!123` | 全部管理端菜单与系统设置 |
| 学生（参赛负责人） | `student01` ~ `student08` | `Aa!123` | 学生端菜单；均可在线注册新账号 |

登录失败连续 5 次将锁定 15 分钟；口令采用 `SHA-256(salt + ":" + raw)` 加盐摘要存储，不保存明文。口令规则：6–32 位且不含空格（数字、字母、符号均可，如 `123456`）；学生可在登录页“学生注册”标签自助注册账号并登录，学号、手机、邮箱、学院为选填项。

## 五、功能模块清单

| 端 | 菜单（路由） | 主要能力 |
| --- | --- | --- |
| 公共 | 登录 / 注册（`#/login`） | 管理员、学生双角色登录；学生在线注册（账号、口令校验；学号/手机/邮箱/学院选填） |
| 公共 | 外观设置（登录页右上角 / 顶栏调色盘按钮） | 浅色 / 深色 / 跟随系统一键切换；6 种预设背景（默认、晨曦蓝、碧海青、森屿绿、暮霞橙、蓝图网格）与自定义上传背景图片；遮罩浓度与背景模糊调节；偏好保存在浏览器 localStorage（键 `wx_appearance`），刷新后保持 |
| 公共 | API 配置中心（`#/apiconfig`） | 每个用户自助配置大模型 API（服务商 DeepSeek/OpenAI/通义千问/自定义、API Key、接口地址、模型）与收费形式（平台免费额度 20 次 / 自带密钥 BYOK / 预付费余额 / 按次计费）；密钥 AES 加密存储、页面脱敏展示；支持测试连接、模拟充值、恢复默认；查看本人用量与计费流水 |
| 管理端 | 首页看板（`#/dashboard`） | 8 项核心指标、4 项待办提醒、竞赛与报名状态分布、获奖分布、近期截止竞赛 |
| 管理端 | 竞赛发布（`#/competitions`） | 竞赛新增/编辑（名称、类型、级别、时间、名额、参赛要求、公假说明、报名/提交截止时间、多赛道）、状态流转（筹备中→报名中→已满→评审中→已公示→已结束，禁止越级）、详情与删除 |
| 管理端 | 报名管理（`#/registrations`） | 多条件筛选分页、报名详情（团队/材料/审查记录）、修改、删除；名额满自动关闭报名 |
| 管理端 | 形式审查与查重（`#/reviews`） | 一键形式审查、智能查重（3-gram Jaccard + SimHash 加权，≥0.85 高度疑似 / ≥0.70 人工复核）、人工复核登记 |
| 管理端 | 资料提取（`#/archive`） | 全部报名材料分页检索、单文件下载、按筛选条件批量导出 ZIP |
| 管理端 | 评审专家（`#/experts`） | 专家入库/编辑/删除、工作量统计（已指派/已接受/已评/均分） |
| 管理端 | 专家指派（`#/assignments`） | 按项目指派专家（人数上限校验、同单位/指导教师/回避中自动拦截）、撤回；专家接受/退回 |
| 管理端 | 评审打分（`#/scores`） | 评分列表；按指派单录入五维评分（创新性 25%、商业价值 20%、团队 15%、社会价值 20%、展示 20%，实时计算加权总分） |
| 管理端 | 成绩与复核（`#/results`） | 成绩合成（≥3 位专家取均值、≥5 位去极值、分差>20 标记复核）、按赛道+组别排名、按 10%/20%/30% 评定一/二/三等奖、CSV 导出（带 BOM）、复核申请受理/驳回 |
| 管理端 | 成果库与转化（`#/achievements`） | 项目成果登记/核验/作废、成果转化跟踪（未启动→待对接→洽谈中→已签约→已落地/已终止）、跟进记录时间线 |
| 管理端 | 统计报表（`#/statistics`） | 总览指标、竞赛多维报表、成果转化报表、专家工作量表 |
| 管理端 | Spring AI 助手（`#/ai`） | 竞赛智能问答（工具调用+会话记忆）、通知润色、申报书建议、路演提示词、知识库管理、AI 调用日志 |
| 管理端 | 系统设置（`#/settings`） | 用户管理（新增/编辑/重置口令/启停/删除）、操作日志查询 |
| 管理端/学生 | 个人中心（`#/profile`） | 基本资料修改、口令修改 |
| 学生端 | 首页看板（`#/dashboard`） | 个人参赛统计、可报名竞赛卡片、最近报名 |
| 学生端 | 竞赛报名（`#/signup`） | 竞赛列表与名额进度、在线报名（赛道、学院、团队名称、负责人、指导教师、成员分工、项目简介 ≥80 字）、我的报名查看/修改/撤回 |
| 学生端 | 材料提交（`#/materials`） | 商业计划书（Word：doc/docx）、参赛 PPT（PDF）、佐证材料（pdf/doc/docx/jpg/jpeg/png/zip），格式与 50MB 前端校验；超过材料提交截止时间或竞赛进入评审/公示/结束阶段后锁定禁止上传/删除；形式审查退回补正提示（最多 3 次） |
| 学生端 | 成绩查询（`#/myresults`） | 个人成绩表、评分明细、复核申请与处理结果 |
| 学生端 | 成长历程（`#/growth`） | 参赛历程统计、历史参赛作品与材料/成果徽标、成长时间线（报名、材料、审查、评分、获奖、成果全记录） |
| 学生端 | Spring AI 助手（`#/ai`） | 智能问答（多轮会话）、通知润色、申报书建议、路演辅助 |

## 六、项目目录结构

```
stutest06
├── pom.xml                                Maven 依赖与构建配置
├── README.md                              项目说明（本文件）
├── sql
│   ├── 学科竞赛管理系统.sql              完整交付 SQL：建库 + 19 张表 + 测试数据
│   ├── schema.sql                         启动自动建表脚本（classpath）
│   └── data.sql                           启动自动初始化演示数据（classpath）
├── uploads
│   └── demo                               演示样例文件（BP 样例 docx、PPT/佐证样例 pdf/png）
├── data                                   预览模式 H2 文件库目录（运行时生成，可删除）
├── target/stutest06-0.0.1-SNAPSHOT.jar    可执行 JAR（已打包）
└── src/main
    ├── java/com/ithua/ai
    │   ├── Stutest06Application.java      启动类
    │   ├── annotation/RequireRole.java    角色权限注解（默认仅管理员）
    │   ├── config/                        CommonConfiguration（Spring AI ChatClient/记忆）、MybatisPlusConfiguration、MvcConfiguration
    │   ├── constants/                     BusinessConstants（业务枚举/阈值/状态迁移表）、SystemConstants（AI 系统提示词）
    │   ├── controller/                    16 个控制器（REST 接口）
    │   ├── entity/dto/                    25 个请求 DTO
    │   ├── entity/po/                     19 张表实体
    │   ├── entity/vo/                     统一返回 Result/PageResult/AiAnswerVO 与业务视图 VO
    │   ├── entity/query/                  15 个分页查询对象
    │   ├── exception/                     全局异常与业务异常
    │   ├── interceptor/AuthInterceptor.java 登录拦截与角色校验
    │   ├── mapper/                        19 个 MyBatis-Plus Mapper
    │   ├── repository/                    ChatHistoryRepository（会话索引仓库）
    │   ├── service/ + service/impl/       21 个业务服务实现
    │   ├── tools/CompetitionTools.java    Spring AI @Tool 工具集（7 个 Function Calling 工具）
    │   └── util/                          SessionManager、UserContext、PasswordUtil、TextSimilarityUtil
    └── resources
        ├── application.yaml              正式配置（MySQL + Spring AI 密钥）
        ├── application-preview.yaml      预览配置（H2）
        ├── sql/                          schema.sql / data.sql
        └── static                       前端 SPA（index.html、css/、js/、img/）
```

## 七、数据库表结构概览（21 张表）

| 业务域 | 表名 | 说明 |
| --- | --- | --- |
| 权限基础 | `sys_user` | 用户（管理员/学生，加盐口令、失败锁定、最后登录） |
| 竞赛 | `competition`、`competition_track` | 竞赛批次与赛道（名额、组别、状态） |
| 报名 | `registration`、`team_member` | 报名项目与团队成员分工 |
| 材料 | `material` | 三类材料（BP/PPT/PROOF）及版本、校验、锁定状态 |
| 审查 | `form_review`、`dup_check` | 形式审查记录、查重结果（Jaccard / SimHash / 综合相似度 / 判定结论） |
| 评审 | `expert`、`review_assign`、`review_score` | 评审专家、指派单、五维评分单 |
| 成绩 | `score_result`、`score_appeal` | 成绩合成结果、复核申请 |
| 成果 | `achievement`、`transform_track`、`follow_record` | 项目成果、转化单、跟进记录 |
| 智能 | `ai_knowledge`、`ai_chat_log` | 本地知识库、AI 调用日志 |
| 配置中心 | `user_api_config`、`ai_usage_record` | 用户 API 配置与收费形式（加密密钥、额度/余额/单价、启停）、AI 用量与计费流水（通道、tokens、费用、成功状态） |
| 审计 | `operation_log` | 操作日志（登录、业务变更） |

## 八、核心业务规则速查

- 报名校验：报名窗口开放、名额未满、同一用户同一竞赛限报 1 项、团队 3–15 人、成员数与团队人数一致且姓名不重复、指导教师 ≤3 人、项目名称 ≥4 字、简介 ≥80 字、赛道有效；名额满自动置为"已满"并关闭报名；
- 材料规则：BP 仅 Word（doc/docx）、PPT 仅 PDF、佐证为 pdf/doc/docx/jpg/jpeg/png/zip；单文件 ≤50MB；超过材料提交截止时间或竞赛进入评审中/已公示/已结束阶段后锁定，禁止上传、删除与覆盖；同类型重新上传覆盖原文件并递增版本号；
- 形式审查：自动逐项核验名称/简介/团队/材料齐备性/格式/查重高度疑似，退回次数上限 3 次（超过则结论为不通过）；退回后学生可补正重交；人工复核结论可覆盖自动结论；
- 专家回避：同单位（专家单位=项目学院）、本人为指导教师、状态为回避中/停用的专家均不允许指派；单项目最多 5 位专家；不勾选专家时按工作量自动均衡指派；
- 成绩合成：每个项目至少 3 份"已提交"专家评分方可合成（不足 3 份跳过并在结果中列明）；≥5 份时去掉一个最高分和一个最低分后取平均；分差（最高-最低）>20 标记"需复核"；按赛道+组别分组排名；一/二/三等奖分别约占组内 10%/20%/30%（至少各 1 名）；合成后竞赛自动转为"已公示"。

## 九、Spring AI 模块说明

- **模型接入**：`OpenAiChatModel`（DeepSeek OpenAI 兼容接口 `https://api.deepseek.com`，模型 `deepseek-chat`，温度 0.7）；`CommonConfiguration` 基于模型构建四类 `ChatClient`（问答/润色/申报书/路演），系统提示词集中在 `SystemConstants`；
- **智能问答**：`/ai/qa` → 先按问题检索本地知识库（关键词/标题/分类/内容 2-gram 重叠打分，取最相关 3 条注入上下文）→ `ChatClient` + `defaultTools(CompetitionTools)` 实现 Function Calling（查询竞赛、竞赛详情、我的报名、我的材料、成绩查询、成果查询、知识库检索 7 个 `@Tool`），并按用户隔离会话 `qa-{userId}-{chatId}`；`MessageWindowChatMemory`（`InMemoryChatMemoryRepository`）保留最近 30 条消息；`/ai/memory` 可回看历史消息，`/ai/chat-ids` 查询会话索引；
- **通知润色**：`/ai/polish` 结合竞赛名称与通知草稿，按竞赛通知口吻润色为正式结构文本；
- **申报书建议**：`/ai/proposal` 结合项目名称/参赛竞赛/项目简介/已有亮点，输出商业计划书结构、创新点、市场分析、团队分工与风险应对建议；
- **路演辅助**：`/ai/roadshow` 结合项目名称/参赛竞赛/简介/当前阶段，生成路演结构、开场收尾话术、PPT 页面提示词与答辩问题预演；
- **知识库**：`ai_knowledge`（管理员维护：标题、分类、关键词、内容、状态），问答时自动检索注入上下文；
- **日志审计**：每次调用写入 `ai_chat_log`（调用类型 chatType、用户 ID/账号、问题、回答、时间），管理员可在"AI 调用日志"按类型/用户/关键字检索并查看完整问答；
- **用户 API 配置中心**：每个登录用户可在 `#/apiconfig` 独立配置服务商、API Key、接口地址与模型，并选择收费形式——`FREE`（平台赠送 20 次）、`BYOK`（自带密钥，`DynamicChatClientFactory` 按用户密钥与预设动态构建 `OpenAiChatModel`/`ChatClient`，不消耗平台额度）、`PREPAID`（预付费余额按次扣费，支持模拟充值）、`PAY_PER_USE`（按次记账后付费）。密钥经 `ApiKeyCrypto`（AES/CBC）加密落库，仅脱敏回传前端；`AiServiceImpl` 每次调用前由 `UserApiConfigService.checkBeforeCall` 校验额度/余额并决定通道，调用后扣减额度/余额并写入 `ai_usage_record`（含 tokens 与费用）；`\api\api-config` 系列接口提供保存、测试连接、用量流水、充值与恢复默认；
- **降级策略**：模型不可用（网络、额度、超时等）时返回本地知识库/规则模板（`fallback=true`），界面显示"本地备用答复"徽标，不阻断业务。

## 十、测试与验收结果

| 验收项 | 方式 | 结果 |
| --- | --- | --- |
| 后端接口冒烟（权限、报名、材料锁、审查查重、专家指派、评分合成、复核、成果转化、统计、Spring AI 四能力真实调用、AI 日志、API 配置中心真实密钥加密保存/脱敏/连通性/用量流水） | Python 接口自动化脚本 | 139 项通过 / 0 项失败 |
| 前端界面验收（登录校验、管理员 15 路由、学生 8 路由、弹窗、材料卡片、AI 知识库/日志标签、API 配置中心） | 无头 Edge + CDP 自动化 | 35 项通过 / 0 项失败，无 JS 异常 |
| API 配置中心专项（免费额度扣减、预付费余额扣减、用量流水、余额不足拦截降级、BYOK 密钥错误提示、测试连接） | Python 接口自动化 + CDP 界面 | 全部通过，无 JS 异常 |
| 外观设置验收（浅色/深色/跟随系统、预设背景、自定义图片上传压缩、遮罩/模糊、刷新持久化、恢复默认） | 无头 Edge + CDP 自动化（`_extract/e2e_appearance.mjs`） | 13 项通过 / 0 项失败，无 JS 异常 |
| 界面截图人工审阅 | 登录页、看板、竞赛、审查、评分、成绩复核、成果、统计、AI、学生端等 | 布局统一、配色一致、无溢出与遮挡 |

## 十一、常见问题

1. **端口被占用**：`--server.port=18080` 指定其他端口；
2. **MySQL 连接失败**：核对 `application.yaml` 中 `url/username/password` 与 MySQL 服务状态，或先用 `--spring.profiles.active=preview` 预览；
3. **AI 返回"本地备用模板"**：检查 `application.yaml` 中 `api-key`（或环境变量 `DEEPSEEK_API_KEY`）、网络与 `base-url`；
4. **上传提示格式不符**：仅接受对应类型的扩展名白名单，且单文件不超过 50MB；报名截止后无法再提交材料；
5. **数据库重置**：删除 `competition_manager` 库（或预览模式删除 `data/` 目录）后重启，自动重新建表与灌入演示数据。

## 十二、云端部署（Docker / 云服务器，可选）

> 说明：WorkBuddy 自带「发布为应用」仅支持 Node.js / Python / Go / 静态站点，**不支持 Java / Spring Boot**；如需公网访问，请将本系统部署到提供 JVM / 容器的云平台。仓库已内置 `Dockerfile` 与 `.dockerignore`。

### 12.1 方案一：支持 Docker 的云平台（推荐，免服务器）

本目录已准备 `Dockerfile`、`render.yaml`（Render Blueprint）与 `.gitignore`，把 `stutest06` 推送到 GitHub 后即可部署：

1. 在 GitHub 新建空仓库，把 `stutest06` 目录内容推送上去（`.gitignore` 已保留 `target/stutest06-0.0.1-SNAPSHOT.jar`，约 46.6 MB，请使用 HTTPS 或 SSH 正常推送，勿用网页拖拽）；
2. **Render**：控制台 New → Blueprint → 选择该仓库，自动读取根目录 `render.yaml`，按 `Dockerfile` 构建镜像（基础镜像 `eclipse-temurin:17-jre`，无需云端再执行 Maven），默认 `preview` 模式（内嵌 H2，自动建表写入演示数据），监听平台注入的 `PORT`；部署完成即得到 `https://<服务名>.onrender.com` 公网地址（免费实例空闲会休眠，首次访问需等待唤醒）；
3. **Zeabur / Railway**：同样推送仓库后在平台新建项目并选择该仓库，平台自动识别 `Dockerfile` 构建；无需额外配置文件；
4. 数据持久化（可选）：将平台卷挂载到 `/app/data`（预览库文件）与 `/app/uploads`（上传材料）；不挂载时容器重建会恢复初始演示数据；
5. 连接云数据库 MySQL（可选）：
   - 在云数据库创建库 `competition_manager` 并授权账号，可先导入 `sql/学科竞赛管理系统.sql`；
   - 平台设置环境变量：`SPRING_PROFILES_ACTIVE=prod`（任意未定义 profile 即回落到 `application.yaml` 的 MySQL 配置）、`SPRING_DATASOURCE_URL=jdbc:mysql://<host>:3306/competition_manager?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true&allowMultiQueries=true`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`；
6. Spring AI 密钥：在平台环境变量中设置 `DEEPSEEK_API_KEY`（Render 的 `render.yaml` 已声明 `sync: false`，应用 Blueprint 时控制台会提示填写）；未设置时 AI 接口降级为本地规则模板，其余功能不受影响；
7. 建议容器内存 ≥ 1 GB；`JAVA_OPTS` 在镜像中默认为 `-Xms256m -Xmx512m -Dfile.encoding=UTF-8`。Render 免费实例只有 512 MB 内存，`render.yaml` 已预设精简参数 `-Xms128m -Xmx256m -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=64m -XX:+UseSerialGC -Xss512k`，实测启动并完成一次 AI 问答峰值约 350 MB，可稳定运行（免费实例空闲 15 分钟会休眠，再次访问需等待约 30~60 秒唤醒）。

### 12.2 方案二：自有云服务器（轻量应用服务器 / ECS）

`deploy/` 目录已备好全部部署文件：`deploy.sh`（一键安装并注册 systemd 常驻服务）、`competition-ai.service`（systemd 单元样例）、`nginx.competition.conf`（Nginx 反向代理 80 端口样例）、`docker-compose.yml`（Docker 方式）。

```bash
# 方式 A：JDK 17 直接运行（推荐，最轻）
# 1) 上传 JAR 与部署脚本到服务器
scp stutest06/target/stutest06-0.0.1-SNAPSHOT.jar stutest06/deploy/deploy.sh root@<服务器IP>:/root/
# 2) 登录服务器执行（preview 免 MySQL；正式环境把 preview 换成 mysql 并修改 /opt/competition/app.env 的数据库账号）
ssh root@<服务器IP>
apt install -y openjdk-17-jre-headless      # CentOS: yum install -y java-17-openjdk-headless
bash deploy.sh /root/stutest06-0.0.1-SNAPSHOT.jar preview 8080
# 3) 云控制台安全组放行 TCP 8080，浏览器访问 http://<服务器IP>:8080
# 4) 绑定 80 端口/域名：复制 deploy/nginx.competition.conf 到 /etc/nginx/conf.d/ 并改 server_name，nginx -t && systemctl reload nginx

# 方式 B：Docker Compose（服务器已装 Docker）
# 在 stutest06 目录上传整个工程后执行：
docker compose -f deploy/docker-compose.yml up -d --build    # 访问 http://<服务器IP>/
docker compose -f deploy/docker-compose.yml logs -f

# 方式 C：不用脚本的手动运行（临时验证）
java -jar stutest06-0.0.1-SNAPSHOT.jar --spring.profiles.active=preview --server.port=8080
```

data 目录与上传目录位于 `/opt/competition/data`、`/opt/competition/uploads`（Docker 方式为命名卷 `app-data`、`app-uploads`），备份或迁移时整体拷贝即可。

### 12.3 方案三：本机临时公网演示（内网穿透，仅答辩应急）

用 `cloudflared tunnel --url http://localhost:18080` 或 ngrok 将本机服务映射为临时公网地址。仅在本机开机且程序运行时有效，重启即换地址，适合临时演示，不属于真正的云端部署。

---

作者：wx　　2026 年 12 月
