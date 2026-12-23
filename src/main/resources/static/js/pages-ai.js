/* ==========================================================================
 * Spring AI 智能助手页面：智能问答（多轮记忆 + 业务工具调用）、通知润色、
 * 申报书建议、路演提示词，管理员另含知识库维护与 AI 调用日志
 * 作者：wx
 * ========================================================================== */
PAGES.ai = {
  render: async function (main) {
    var admin = isAdmin();
    var dd = dict();
    var tabs = [
      { key: 'qa', label: '竞赛智能问答', icon: 'robot' },
      { key: 'polish', label: '通知智能润色', icon: 'edit' },
      { key: 'proposal', label: '申报书辅助建议', icon: 'file' },
      { key: 'roadshow', label: '路演提示词辅助', icon: 'star' }
    ];
    if (admin) {
      tabs.push({ key: 'kb', label: '知识库管理', icon: 'book' });
      tabs.push({ key: 'logs', label: 'AI 调用日志', icon: 'layers' });
    }
    var tabKeys = tabs.map(function (t) { return t.key; });
    var parsedTab = (parseHash().params || {}).tab;
    var activeTab = tabKeys.indexOf(parsedTab) >= 0 ? parsedTab : 'qa';

    /* ---------- 页面骨架 ---------- */
    main.innerHTML =
      '<div class="page-head"><div><div class="page-title">Spring AI 智能助手</div>' +
      '<div class="page-desc">基于 Spring AI ChatClient 接入 DeepSeek 大模型，融合系统知识库检索与业务工具调用（Function Calling），提供问答、润色、申报与路演辅助</div></div>' +
      '<div class="page-actions"><span class="badge green">' + icon('sparkles', 12) + ' Spring AI 1.0.1</span><span class="badge">DeepSeek · deepseek-chat</span></div></div>' +
      '<div class="ai-panel">' +
        '<div class="ai-tabs">' +
          tabs.map(function (t) {
            return '<button type="button" class="ai-tab' + (t.key === activeTab ? ' active' : '') + '" data-ai-tab="' + t.key + '">' + icon(t.icon, 15) + esc(t.label) + '</button>';
          }).join('') +
        '</div>' +
        /* 智能问答 */
        '<div class="ai-tab-panel' + (activeTab === 'qa' ? '' : ' hidden') + '" id="ai-panel-qa">' +
          '<div class="flex between gap8 wrap" style="padding:12px 18px;border-bottom:1px solid var(--border);background:var(--surface-3)">' +
            '<div class="small muted">支持多轮对话记忆、知识库检索增强与竞赛/报名/材料/成绩等业务数据工具调用；回答内容由 AI 生成，请以系统实际业务数据为准</div>' +
            '<button type="button" class="btn btn-xs" id="chat-new">' + icon('plus', 12) + '开启新对话</button>' +
          '</div>' +
          '<div class="chat-box" id="chat-box"></div>' +
          '<div class="chat-input-bar">' +
            '<textarea id="chat-input" placeholder="请输入你的问题，例如：现在有哪些竞赛可以报名？报名名额满了会怎样？（Enter 发送，Shift+Enter 换行）"></textarea>' +
            '<button type="button" class="btn btn-primary" id="chat-send">' + icon('send', 14) + '发送</button>' +
          '</div>' +
          '<div style="padding:10px 18px 16px;border-top:1px dashed var(--border);display:flex;gap:8px;flex-wrap:wrap;background:var(--surface-3)">' +
            '<span class="muted small" style="line-height:24px">试试问：</span>' +
            ['现在有哪些竞赛可以报名？', '报名名额满了会怎样？', '材料提交截止后还能修改吗？', '评审成绩是怎么合成和排名的？', '成绩复核如何申请与处理？', '知识库中关于材料规范有哪些要求？'].map(function (q) {
              return '<button type="button" class="btn btn-xs btn-soft" data-ask="' + esc(q) + '">' + esc(q) + '</button>';
            }).join('') +
          '</div>' +
        '</div>' +
        /* 通知智能润色 */
        '<div class="ai-tab-panel' + (activeTab === 'polish' ? '' : ' hidden') + '" id="ai-panel-polish">' +
          '<div class="ai-form"><div class="form-grid">' +
            field('竞赛名称（选填）', inputHtml('pl-comp', 'competitionName', '', { placeholder: '如 2026年大学生创新创业大赛校内选拔赛' })) +
            field('通知草稿', textareaHtml('pl-content', 'content', '', { rows: 6, maxlength: 4000, placeholder: '粘贴需要润色的竞赛通知草稿，例如：各位同学，本周五之前要报名，材料记得交，过了时间不能改了…' }), { full: true, req: true, hint: 'Spring AI 将把草稿润色为结构清晰、措辞规范的正式竞赛通知，保留关键时间节点与要求' }) +
            '</div>' +
            '<div class="flex gap8 mt12"><button type="button" class="btn btn-primary" id="pl-btn">' + icon('sparkles', 15) + '智能润色</button>' +
            '<button type="button" class="btn" id="pl-reset">清空</button></div>' +
            '<div class="ai-result hidden mt16" id="pl-result"></div>' +
            '<div class="step-hint mt12">' + icon('info', 14) + '<span>润色仅优化表达与结构，不会虚构未提供的报名时间、名额或材料要求；涉及具体数值请以竞赛发布信息为准。</span></div>' +
          '</div>' +
        '</div>' +
        /* 申报书辅助建议 */
        '<div class="ai-tab-panel' + (activeTab === 'proposal' ? '' : ' hidden') + '" id="ai-panel-proposal">' +
          '<div class="ai-form"><div class="form-grid">' +
            field('项目名称', inputHtml('pr-name', 'projectName', '', { placeholder: '如 智赛通——学科竞赛智能辅助平台', required: true }), { req: true }) +
            field('参赛竞赛（选填）', inputHtml('pr-comp', 'competitionName', '', { placeholder: '如 2026年大学生创新创业大赛校内选拔赛' })) +
            field('项目简介', textareaHtml('pr-intro', 'intro', '', { rows: 4, maxlength: 2000, placeholder: '简述项目背景、核心功能、技术方案与团队情况' }), { full: true, req: true }) +
            field('已有亮点 / 特色（选填）', textareaHtml('pr-highlights', 'highlights', '', { rows: 2, maxlength: 1000, placeholder: '如 已获软件著作权、已落地试点、具备某项技术壁垒等' }), { full: true }) +
            '</div>' +
            '<div class="flex gap8 mt12"><button type="button" class="btn btn-primary" id="pr-btn">' + icon('sparkles', 15) + '生成申报建议</button>' +
            '<button type="button" class="btn" id="pr-reset">清空</button></div>' +
            '<div class="ai-result hidden mt16" id="pr-result"></div>' +
            '<div class="step-hint mt12">' + icon('info', 14) + '<span>建议内容围绕商业计划书结构、创新点提炼、市场分析、团队分工与风险应对展开，请结合项目真实情况取舍。</span></div>' +
          '</div>' +
        '</div>' +
        /* 路演提示词辅助 */
        '<div class="ai-tab-panel' + (activeTab === 'roadshow' ? '' : ' hidden') + '" id="ai-panel-roadshow">' +
          '<div class="ai-form"><div class="form-grid">' +
            field('项目名称', inputHtml('rd-name', 'projectName', '', { placeholder: '如 智赛通——学科竞赛智能辅助平台', required: true }), { req: true }) +
            field('参赛竞赛（选填）', inputHtml('rd-comp', 'competitionName', '', { placeholder: '填写参赛竞赛名称' })) +
            field('项目简介', textareaHtml('rd-intro', 'intro', '', { rows: 3, maxlength: 2000, placeholder: '简述项目定位、核心功能与亮点' }), { full: true, req: true }) +
            field('当前项目阶段', selectHtml('rd-stage', 'stage', dd.projectStages || [], (dd.projectStages || ['创意构想'])[0])) +
            '</div>' +
            '<div class="flex gap8 mt12"><button type="button" class="btn btn-primary" id="rd-btn">' + icon('sparkles', 15) + '生成路演提示词</button>' +
            '<button type="button" class="btn" id="rd-reset">清空</button></div>' +
            '<div class="ai-result hidden mt16" id="rd-result"></div>' +
            '<div class="step-hint mt12">' + icon('info', 14) + '<span>生成内容包含路演结构、开场与收尾话术、PPT 页面提示词与答辩问题预演，可复制到演示文稿或 AI 绘图工具中使用。</span></div>' +
          '</div>' +
        '</div>' +
        (admin ? (
          /* 知识库管理 */
          '<div class="ai-tab-panel' + (activeTab === 'kb' ? '' : ' hidden') + '" id="ai-panel-kb"><div class="card-bd" id="kb-box">' + loadingHtml() + '</div></div>' +
          /* AI 调用日志 */
          '<div class="ai-tab-panel' + (activeTab === 'logs' ? '' : ' hidden') + '" id="ai-panel-logs"><div id="logs-box">' + loadingHtml() + '</div></div>'
        ) : '') +
      '</div>';

    /* ---------- 智能问答逻辑 ---------- */
    var chatBox = document.getElementById('chat-box');
    var chatInput = document.getElementById('chat-input');
    var sendBtn = document.getElementById('chat-send');
    var sending = false;
    var chatSuffix = sessionStorage.getItem('wx_ai_suffix') || '';
    var chatFullId = sessionStorage.getItem('wx_ai_chat') || '';
    if (!chatSuffix) {
      chatSuffix = Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-3);
      sessionStorage.setItem('wx_ai_suffix', chatSuffix);
    }
    function welcome() {
      chatBox.innerHTML = '<div class="chat-row"><div class="chat-avatar">AI</div><div class="chat-bubble">' +
        '<p>你好，我是 <b>Spring AI 智能助手</b>，可以帮你：</p>' +
        '<ul style="margin:8px 0 8px 18px;padding:0;line-height:1.9"><li>查询竞赛列表、报名时间、名额与参赛要求</li>' +
        '<li>了解报名流程、材料提交规范与截止时间锁定规则</li>' +
        '<li>查询本人报名项目、材料提交情况与评审成绩</li>' +
        '<li>说明形式审查、查重、专家回避、成绩合成与复核等业务规则</li></ul>' +
        '<p class="muted">支持多轮连续提问，直接输入问题即可开始对话。</p>' +
        '<div class="chat-meta">Spring AI ChatClient · 知识库增强 · 业务工具调用</div>' +
        '</div></div>';
    }
    function scrollChat() { chatBox.scrollTop = chatBox.scrollHeight; }
    function appendUser(text) {
      chatBox.insertAdjacentHTML('beforeend', '<div class="chat-row user"><div class="chat-avatar">我</div>' +
        '<div class="chat-bubble"><div>' + esc(text).replace(/\n/g, '<br>') + '</div></div></div>');
      scrollChat();
    }
    function appendAi(content, data) {
      var meta = (data && data.fallback ? '<span class="badge amber">本地备用答复</span> ' : '<span class="badge green">DeepSeek 已响应</span> ') +
        'Spring AI 1.0.1 · deepseek-chat' + (data && data.tip ? ' · 会话 ' + esc(String(data.tip).slice(0, 26)) : '');
      chatBox.insertAdjacentHTML('beforeend', '<div class="chat-row"><div class="chat-avatar">AI</div>' +
        '<div class="chat-bubble">' + (data ? md(content) : '<div>' + esc(content).replace(/\n/g, '<br>') + '</div>') +
        (data ? '<div class="chat-meta">' + meta + '</div>' : '') + '</div></div>');
      scrollChat();
    }
    async function loadChatMemory() {
      if (!chatFullId || chatFullId.indexOf('qa-') !== 0) { welcome(); return; }
      try {
        var list = await api.get('/ai/memory?chatId=' + encodeURIComponent(chatFullId));
        if (list && list.length) {
          chatBox.innerHTML = '';
          list.forEach(function (m) {
            if (m.role === 'user') appendUser(m.content);
            else appendAi(m.content, null);
          });
        } else {
          welcome();
        }
      } catch (e) { welcome(); }
    }
    async function sendQuestion(text) {
      var q = (text === undefined ? chatInput.value : text).trim();
      if (!q) { toast('请输入你的问题', 'warn'); return; }
      if (sending) return;
      sending = true;
      sendBtn.disabled = true;
      setBtnLoading(sendBtn, true, '思考中…');
      appendUser(q);
      chatInput.value = '';
      var typingId = 'typing-' + Date.now();
      chatBox.insertAdjacentHTML('beforeend', '<div class="chat-row" id="' + typingId + '"><div class="chat-avatar">AI</div>' +
        '<div class="chat-bubble"><div class="typing"><i></i><i></i><i></i></div><div class="chat-meta">Spring AI 正在检索知识库并调用业务工具，请稍候…</div></div></div>');
      scrollChat();
      try {
        var data = await api.post('/ai/qa', { question: q, chatId: chatSuffix });
        var tp = document.getElementById(typingId);
        if (tp) tp.parentNode.removeChild(tp);
        appendAi(data.content || '', data);
        if (data.tip) {
          chatFullId = data.tip;
          sessionStorage.setItem('wx_ai_chat', chatFullId);
        }
      } catch (err) {
        var tp2 = document.getElementById(typingId);
        if (tp2) tp2.parentNode.removeChild(tp2);
        appendAi('回答失败：' + (err.message || '请稍后重试'), null);
      } finally {
        sending = false;
        sendBtn.disabled = false;
        setBtnLoading(sendBtn, false);
      }
    }
    loadChatMemory();

    /* ---------- 管理端知识库 / 日志 ---------- */
    var kbLoaded = false, logsLoaded = false, kbKeyword = '';
    var logFilter = { chatType: '', username: '', keyword: '' };
    var logsPd = null;

    function chatTypeLabel(t) {
      return ({ qa: '竞赛智能问答', polish: '通知智能润色', proposal: '申报书建议', roadshow: '路演提示词' })[t] || t || '—';
    }

    async function loadKb() {
      var box = document.getElementById('kb-box');
      if (!box) return;
      box.innerHTML = loadingHtml('正在加载知识库…');
      try {
        var list = await api.get('/ai/knowledge' + (kbKeyword ? '?keyword=' + encodeURIComponent(kbKeyword) : ''));
        var items = (list || []).map(function (k) {
          return '<div class="kb-item"><div class="flex between wrap gap8">' +
            '<div class="kb-title">' + esc(k.title) + ' <span class="badge cyan">' + esc(k.category || '未分类') + '</span>' +
              (Number(k.status) === 1 ? badge('启用') : badge('停用')) + '</div>' +
            '<div class="act"><button type="button" class="btn btn-xs" data-ai-act="kb-edit" data-id="' + k.id + '">编辑</button>' +
            '<button type="button" class="btn btn-xs btn-link danger" data-ai-act="kb-del" data-id="' + k.id + '" data-name="' + esc(k.title) + '">删除</button></div></div>' +
            '<div class="small muted" style="margin-top:6px">关键词：' + esc(k.keywords || '—') + ' · 创建时间 ' + fmt(k.createTime) + '</div>' +
            '<div class="kb-content">' + esc(k.content) + '</div></div>';
        }).join('');
        box.innerHTML = '<div class="toolbar" style="border:1px solid var(--border);border-radius:10px;margin-bottom:14px">' +
          '<div class="search-box">' + icon('search', 15) + '<input class="input" id="kb-kw" placeholder="搜索知识标题 / 关键词 / 内容" value="' + esc(kbKeyword) + '"></div>' +
          '<button type="button" class="btn btn-primary btn-sm" id="kb-search">查询</button>' +
          '<button type="button" class="btn btn-sm" id="kb-reset">重置</button>' +
          '<div class="grow"></div>' +
          '<button type="button" class="btn btn-primary btn-sm" id="kb-add">' + icon('plus', 14) + '新增知识条目</button>' +
          '</div>' +
          '<div class="step-hint mb12">' + icon('info', 14) + '<span>知识库内容将作为竞赛智能问答的检索增强来源：系统按关键词命中、标题/分类与内容 2-gram 重叠度对条目打分，召回最相关的 3 条注入 Prompt。当前共 ' + (list || []).length + ' 条。</span></div>' +
          (items || emptyHtml('暂无知识条目'));
        kbLoaded = true;
      } catch (e) {
        box.innerHTML = errorHtml(e.message || '知识库加载失败');
      }
    }

    function openKbForm(rec) {
      var k = rec || { title: '', category: '竞赛规则', keywords: '', content: '', status: 1 };
      showModal({
        title: rec ? '编辑知识条目' : '新增知识条目',
        width: 'md',
        html: '<form id="kb-form" autocomplete="off"><div class="form-grid">' +
          field('知识标题', inputHtml('kb-title', 'title', k.title, { placeholder: '如 材料提交截止时间与修改规则', required: true }), { req: true }) +
          field('知识分类', inputHtml('kb-category', 'category', k.category || '', { placeholder: '如 竞赛规则 / 材料规范 / 评审办法 / 成果转化' })) +
          field('检索关键词（顿号或逗号分隔）', inputHtml('kb-keywords', 'keywords', k.keywords || '', { placeholder: '如 材料,截止,修改,上传' }), { full: true, hint: '关键词用于问答检索加权，建议包含用户可能提问的业务词' }) +
          field('知识内容', textareaHtml('kb-content', 'content', k.content || '', { rows: 6, maxlength: 2000, placeholder: '填写准确的业务规则或说明，AI 将依据此内容回答学生问题' }), { full: true, req: true }) +
          field('状态', selectHtml('kb-status', 'status', [{ value: 1, label: '启用（参与检索）' }, { value: 0, label: '停用' }], k.status === undefined ? 1 : k.status)) +
          '</div></form>',
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="kb-save">' + (rec ? '保存修改' : '保存条目') + '</button>',
        onMount: function (modal, close) {
          var btn = modal.querySelector('#kb-save');
          btn.onclick = async function () {
            var v = formValues(modal.querySelector('#kb-form'));
            if (!v.title) { toast('请输入知识标题', 'error'); return; }
            if (!v.content) { toast('请输入知识内容', 'error'); return; }
            v.status = Number(v.status);
            setBtnLoading(btn, true, '保存中…');
            try {
              if (rec) await api.put('/ai/knowledge/' + rec.id, v);
              else await api.post('/ai/knowledge', v);
              toast(rec ? '知识条目已更新' : '知识条目已新增', 'success');
              close(); loadKb();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function loadLogs(page) {
      var box = document.getElementById('logs-box');
      if (!box) return;
      box.innerHTML = loadingHtml('正在加载 AI 调用日志…');
      try {
        logsPd = await api.get('/ai/logs?' + qs({ current: page || 1, size: 10, chatType: logFilter.chatType, username: logFilter.username, keyword: logFilter.keyword }));
        var rows = (logsPd.records || []).map(function (l) {
          return '<tr><td class="small nowrap">' + fmt(l.createTime) + '</td>' +
            '<td><b>' + esc(l.username || '—') + '</b></td>' +
            '<td>' + badge(chatTypeLabel(l.chatType)) + '</td>' +
            '<td class="small" style="max-width:280px"><div class="clamp2" title="' + esc(l.question || '') + '">' + esc(l.question || '—') + '</div></td>' +
            '<td class="small" style="max-width:360px"><div class="clamp2" title="' + esc(l.answer || '') + '">' + esc((l.answer || '').replace(/[#*`>|]/g, '').slice(0, 120)) + '</div></td>' +
            '<td><button type="button" class="btn btn-xs" data-ai-act="log-view" data-id="' + l.id + '">查看完整内容</button></td></tr>';
        }).join('');
        box.innerHTML = '<div class="card-bd">' +
          '<div class="toolbar" style="border:1px solid var(--border);border-radius:10px;margin-bottom:14px">' +
            '<select class="select" id="lg-type"><option value="">全部调用类型</option>' +
              [{ k: 'qa', n: '竞赛智能问答' }, { k: 'polish', n: '通知智能润色' }, { k: 'proposal', n: '申报书建议' }, { k: 'roadshow', n: '路演提示词' }].map(function (x) {
                return '<option value="' + x.k + '"' + (logFilter.chatType === x.k ? ' selected' : '') + '>' + x.n + '</option>';
              }).join('') + '</select>' +
            '<input class="input" id="lg-user" placeholder="调用用户账号" value="' + esc(logFilter.username) + '" style="width:140px">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="lg-kw" placeholder="问题 / 回答关键字" value="' + esc(logFilter.keyword) + '"></div>' +
            '<button type="button" class="btn btn-primary btn-sm" id="lg-search">查询</button>' +
            '<button type="button" class="btn btn-sm" id="lg-reset">重置</button>' +
            '<div class="grow"></div><span class="muted small">共 ' + (logsPd.total || 0) + ' 条调用记录</span>' +
          '</div>' +
          '<div class="table-wrap" style="border:1px solid var(--border);border-radius:10px;overflow:hidden"><table class="table"><thead><tr>' +
            '<th>调用时间</th><th>调用用户</th><th>调用类型</th><th>问题 / 输入摘要</th><th>AI 回答摘要</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="6">' + emptyHtml('暂无 AI 调用记录') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(logsPd, '条调用') + '</div>';
        bindPager(box, logsPd, function (p) { loadLogs(p); });
        logsLoaded = true;
      } catch (e) {
        box.innerHTML = '<div class="card-bd">' + errorHtml(e.message || 'AI 日志加载失败') + '</div>';
      }
    }

    /* ---------- 其他三类 AI 辅助 ---------- */
    var aiResults = {};
    async function callAi(btn, type, url, body, boxId, title) {
      var box = document.getElementById(boxId);
      box.classList.remove('hidden');
      setBtnLoading(btn, true, 'Spring AI 生成中…');
      box.innerHTML = '<div class="ai-result-hd"><span style="display:inline-flex;align-items:center;gap:6px">' + icon('sparkles', 15) + esc(title) + '</span></div>' +
        '<div class="ai-result-bd">' + loadingHtml('正在调用 DeepSeek 大模型生成内容，请稍候…') + '</div>';
      try {
        var data = await api.post(url, body);
        aiResults[type] = data.content || '';
        box.innerHTML = '<div class="ai-result-hd"><span style="display:inline-flex;align-items:center;gap:6px">' + icon('sparkles', 15) + esc(title) + '</span>' +
          '<span class="flex gap8">' + (data.fallback ? '<span class="badge amber">本地备用模板</span>' : '<span class="badge green">DeepSeek 已响应</span>') +
          '<button type="button" class="btn btn-xs" data-copy-ai="' + type + '">' + icon('copy', 12) + '复制结果</button></span></div>' +
          '<div class="ai-result-bd">' + md(data.content || '') + '</div>' +
          (data.tip ? '<div class="ai-note">' + esc(data.tip) + '</div>' : '');
        box.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      } catch (e) {
        box.innerHTML = '<div class="ai-result-hd"><span>' + esc(title) + '</span></div>' +
          '<div class="ai-result-bd"><p style="color:var(--danger)">' + esc(e.message || '生成失败，请稍后重试') + '</p></div>';
        toast(e.message || '生成失败', 'error');
      } finally {
        setBtnLoading(btn, false);
      }
    }

    /* ---------- 事件绑定 ---------- */
    main.onclick = async function (e) {
      var tabBtn = e.target.closest('[data-ai-tab]');
      if (tabBtn) {
        var key = tabBtn.getAttribute('data-ai-tab');
        main.querySelectorAll('[data-ai-tab]').forEach(function (b) {
          b.classList.toggle('active', b.getAttribute('data-ai-tab') === key);
        });
        main.querySelectorAll('.ai-tab-panel').forEach(function (p) {
          p.classList.toggle('hidden', p.id !== 'ai-panel-' + key);
        });
        if (key === 'kb' && !kbLoaded) loadKb();
        if (key === 'logs' && !logsLoaded) loadLogs(1);
        return;
      }
      if (e.target.closest('#chat-new')) {
        chatSuffix = Math.random().toString(36).slice(2, 10) + Date.now().toString(36).slice(-3);
        chatFullId = '';
        sessionStorage.setItem('wx_ai_suffix', chatSuffix);
        sessionStorage.removeItem('wx_ai_chat');
        welcome();
        chatInput.focus();
        toast('已开启新对话，历史记忆已隔离', 'info');
        return;
      }
      if (e.target.closest('#chat-send')) { sendQuestion(); return; }
      var ask = e.target.closest('[data-ask]');
      if (ask) { chatInput.value = ask.getAttribute('data-ask'); chatInput.focus(); return; }

      if (e.target.closest('#pl-btn')) {
        var content = document.getElementById('pl-content').value.trim();
        if (!content) { toast('请先粘贴需要润色的通知草稿', 'error'); return; }
        callAi(e.target.closest('#pl-btn'), 'polish', '/ai/polish', {
          content: content, competitionName: document.getElementById('pl-comp').value.trim()
        }, 'pl-result', '竞赛通知智能润色结果');
        return;
      }
      if (e.target.closest('#pl-reset')) {
        document.getElementById('pl-content').value = '';
        document.getElementById('pl-comp').value = '';
        document.getElementById('pl-result').classList.add('hidden');
        return;
      }
      if (e.target.closest('#pr-btn')) {
        var pname = document.getElementById('pr-name').value.trim();
        var pintro = document.getElementById('pr-intro').value.trim();
        if (!pname) { toast('请填写项目名称', 'error'); return; }
        if (!pintro) { toast('请填写项目简介', 'error'); return; }
        callAi(e.target.closest('#pr-btn'), 'proposal', '/ai/proposal', {
          projectName: pname, intro: pintro,
          competitionName: document.getElementById('pr-comp').value.trim(),
          highlights: document.getElementById('pr-highlights').value.trim()
        }, 'pr-result', '申报书辅助建议');
        return;
      }
      if (e.target.closest('#pr-reset')) {
        document.getElementById('pr-name').value = '';
        document.getElementById('pr-comp').value = '';
        document.getElementById('pr-intro').value = '';
        document.getElementById('pr-highlights').value = '';
        document.getElementById('pr-result').classList.add('hidden');
        return;
      }
      if (e.target.closest('#rd-btn')) {
        var rname = document.getElementById('rd-name').value.trim();
        var rintro = document.getElementById('rd-intro').value.trim();
        if (!rname) { toast('请填写项目名称', 'error'); return; }
        if (!rintro) { toast('请填写项目简介', 'error'); return; }
        callAi(e.target.closest('#rd-btn'), 'roadshow', '/ai/roadshow', {
          projectName: rname, intro: rintro,
          competitionName: document.getElementById('rd-comp').value.trim(),
          stage: document.getElementById('rd-stage').value
        }, 'rd-result', '路演提示词辅助');
        return;
      }
      if (e.target.closest('#rd-reset')) {
        document.getElementById('rd-name').value = '';
        document.getElementById('rd-comp').value = '';
        document.getElementById('rd-intro').value = '';
        document.getElementById('rd-result').classList.add('hidden');
        return;
      }
      var cp = e.target.closest('[data-copy-ai]');
      if (cp) {
        var txt = aiResults[cp.getAttribute('data-copy-ai')] || '';
        if (txt) copyText(txt);
        return;
      }

      /* 知识库 */
      if (e.target.closest('#kb-add')) { openKbForm(null); return; }
      if (e.target.closest('#kb-search')) {
        kbKeyword = document.getElementById('kb-kw').value.trim();
        loadKb(); return;
      }
      if (e.target.closest('#kb-reset')) { kbKeyword = ''; loadKb(); return; }
      var kbAct = e.target.closest('[data-ai-act]');
      if (kbAct) {
        var act = kbAct.getAttribute('data-ai-act');
        if (act === 'kb-edit') {
          var id = kbAct.getAttribute('data-id');
          try {
            var all = await api.get('/ai/knowledge');
            var found = (all || []).filter(function (x) { return String(x.id) === String(id); })[0];
            if (found) openKbForm(found);
          } catch (err) { toast(err.message, 'error'); }
          return;
        }
        if (act === 'kb-del') {
          var okd = await confirmDialog('确定删除知识条目「' + kbAct.getAttribute('data-name') + '」吗？删除后智能问答将不再检索该内容。', { title: '删除知识条目', okText: '删除', danger: true });
          if (!okd) return;
          try { await api.del('/ai/knowledge/' + kbAct.getAttribute('data-id')); toast('知识条目已删除', 'success'); loadKb(); }
          catch (err) { toast(err.message, 'error'); }
          return;
        }
        if (act === 'log-view') {
          var lid = kbAct.getAttribute('data-id');
          var row = ((logsPd && logsPd.records) || []).filter(function (x) { return String(x.id) === String(lid); })[0];
          if (!row) return;
          var closeRef = showModal({
            title: 'AI 调用详情 · ' + chatTypeLabel(row.chatType),
            width: 'lg',
            html: '<div class="kv-grid">' +
              kvHtml('调用时间', fmt(row.createTime)) + kvHtml('调用用户', esc(row.username || '—')) +
              kvHtml('调用类型', esc(chatTypeLabel(row.chatType))) + kvHtml('记录编号', '#' + esc(row.id)) +
              '</div>' +
              '<div class="section-title mt16">问题 / 输入内容</div>' +
              '<div class="kb-content" style="background:var(--surface-2);border:1px solid var(--border);border-radius:8px;padding:10px 12px">' + esc(row.question || '—') + '</div>' +
              '<div class="flex between mt16" style="margin-bottom:6px"><div class="section-title" style="margin:0">AI 回答内容</div>' +
              '<button type="button" class="btn btn-xs" id="log-copy">' + icon('copy', 12) + '复制回答</button></div>' +
              '<div class="ai-result" style="margin-top:0"><div class="ai-result-bd">' + md(row.answer || '') + '</div></div>',
            footer: '<button type="button" class="btn" data-modal-close>关闭</button>',
            onMount: function (modal) {
              var cb = modal.querySelector('#log-copy');
              if (cb) cb.onclick = function () { copyText(row.answer || ''); };
            }
          });
          return;
        }
      }

      /* 日志筛选 */
      if (e.target.closest('#lg-search')) {
        logFilter.chatType = document.getElementById('lg-type').value;
        logFilter.username = document.getElementById('lg-user').value.trim();
        logFilter.keyword = document.getElementById('lg-kw').value.trim();
        loadLogs(1); return;
      }
      if (e.target.closest('#lg-reset')) {
        logFilter = { chatType: '', username: '', keyword: '' };
        loadLogs(1); return;
      }
    };

    chatInput.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendQuestion();
      }
    });

    if (activeTab === 'kb') loadKb();
    if (activeTab === 'logs') loadLogs(1);
  }
};
