/* ==========================================================================
 * 管理端页面（一）：首页看板、竞赛发布、报名管理、资料提取、形式审查与查重
 * 作者：wx
 * ========================================================================== */

/* ---------------- 公共数据辅助 ---------------- */
async function fetchAllCompetitions(params) {
  var data = await api.get('/api/competitions?' + qs(Object.assign({ current: 1, size: 100 }, params || {})));
  return data.records || [];
}
function compSelectHtml(id, list, value, opt) {
  opt = opt || {};
  var opts = list.map(function (c) {
    return { value: String(c.id), label: (c.code ? c.code + ' · ' : '') + c.name + '（' + c.status + '）' };
  });
  return selectHtml(id, id, opts, value === undefined || value === null ? '' : String(value), {
    placeholder: opt.placeholder === undefined ? '全部竞赛' : opt.placeholder,
    required: !!opt.required
  });
}
function kvHtml(label, value, full) {
  return '<div class="kv' + (full ? ' full' : '') + '"><label>' + esc(label) + '</label><div class="kv-val">' +
    (value === null || value === undefined || value === '' ? '<span class="muted">—</span>' : value) + '</div></div>';
}
function localDateTime(offsetDays, hour) {
  var d = new Date();
  d.setDate(d.getDate() + (offsetDays || 0));
  d.setHours(hour === undefined ? 18 : hour, 0, 0, 0);
  function p(n) { return (n < 10 ? '0' : '') + n; }
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + 'T' + p(d.getHours()) + ':' + p(d.getMinutes());
}
function todayStr() {
  var d = new Date();
  function p(n) { return (n < 10 ? '0' : '') + n; }
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate());
}

/* ---------------- 首页看板 ---------------- */
PAGES.dashboard = {
  render: async function (main) {
    if (isAdmin()) await renderAdminDashboard(main);
    else await renderStudentDashboard(main);
  }
};

async function renderAdminDashboard(main) {
  async function load() {
    main.innerHTML = loadingHtml('正在汇总竞赛运行数据…');
    try {
      var d = await api.get('/api/statistics/overview');
      var upcoming = d.upcoming || [];
      var upRows = '';
      if (!upcoming.length) {
        upRows = '<div class="empty">' + icon('trophy', 34) + '<div>当前没有处于“报名中”的竞赛</div></div>';
      } else {
        upcoming.forEach(function (c) {
          upRows += '<tr><td><div class="cell-main">' + esc(c.name) + '</div><div class="cell-sub">' + esc(c.status) +
            ' · 名额 ' + esc(c.registeredCount) + '/' + esc(c.quota) + '（剩余 ' + esc(c.quotaLeft) + '）</div></td>' +
            '<td class="nowrap">' + fmt(c.signupEnd) + '</td>' +
            '<td class="nowrap"><a href="#/competitions">查看</a></td></tr>';
        });
      }
      main.innerHTML =
        '<div class="page-head"><div><div class="page-title">首页看板</div>' +
        '<div class="page-desc">竞赛运行总览 · Spring AI 智能服务与评审业务实时统计</div></div>' +
        '<div class="page-actions"><button type="button" class="btn btn-sm" id="dash-refresh">' + icon('refresh', 15) + '刷新数据</button></div></div>' +
        '<div class="stat-grid">' +
          statCard('竞赛批次总数', d.competitionCount, 'trophy', '', d.signupCompetitionCount + ' 个报名中') +
          statCard('报名项目总数', d.registrationCount, 'users', 'green') +
          statCard('已提交材料数', d.materialCount, 'folder', 'cyan') +
          statCard('注册学生人数', d.studentCount, 'user', 'purple') +
          statCard('评审专家人数', d.expertCount, 'expert', 'amber') +
          statCard('项目成果总数', d.achievementCount, 'award', '', '签约金额 ' + money(d.signAmount) + ' 万元') +
          statCard('成绩记录数', d.resultCount, 'star', 'green') +
          statCard('AI 智能调用次数', d.aiCallCount, 'robot', 'purple', '问答 / 润色 / 申报 / 路演') +
        '</div>' +
        '<div class="todo-strip mt16">' +
          '<div class="todo-item" data-go="reviews"><div><div class="todo-num">' + esc(d.pendingReview) + '</div><div class="todo-label">待形式审查项目</div></div>' + icon('check', 22) + '</div>' +
          '<div class="todo-item" data-go="assignments"><div><div class="todo-num">' + esc(d.pendingAssign) + '</div><div class="todo-label">待指派评审专家</div></div>' + icon('expert', 22) + '</div>' +
          '<div class="todo-item warn" data-go="results"><div><div class="todo-num">' + esc(d.pendingAppeal) + '</div><div class="todo-label">待处理成绩复核</div></div>' + icon('alert', 22) + '</div>' +
          '<div class="todo-item ' + (d.needRecheck > 0 ? 'danger' : '') + '" data-go="results"><div><div class="todo-num">' + esc(d.needRecheck) + '</div><div class="todo-label">需复核成绩项目</div></div>' + icon('star', 22) + '</div>' +
        '</div>' +
        '<div class="grid-2 mt16">' +
          '<div class="card"><div class="card-hd"><h3>竞赛批次状态分布</h3><a class="btn btn-xs btn-ghost" href="#/competitions">竞赛发布</a></div>' +
            '<div class="card-bd">' + barList(d.competitionStatus) + '</div></div>' +
          '<div class="card"><div class="card-hd"><h3>报名项目状态分布</h3><a class="btn btn-xs btn-ghost" href="#/registrations">报名管理</a></div>' +
            '<div class="card-bd">' + barList(d.registrationStatus, 'green') + '</div></div>' +
        '</div>' +
        '<div class="grid-2 mt16">' +
          '<div class="card"><div class="card-hd"><h3>获奖等级结构</h3><span class="muted small">已合成成绩 ' + esc(d.resultCount) + ' 项</span></div>' +
            '<div class="card-bd">' + donut(d.awardStatus, ['#6b46c1', '#2456d6', '#0e7490', '#94a3b8']) + '</div></div>' +
          '<div class="card"><div class="card-hd"><h3>近期报名截止竞赛</h3><a class="btn btn-xs btn-ghost" href="#/competitions">全部竞赛</a></div>' +
            '<div class="table-wrap"><table class="table"><thead><tr><th>竞赛名称</th><th>报名截止</th><th>操作</th></tr></thead><tbody>' +
            (upcoming.length ? upRows : '<tr><td colspan="3">' + upRows + '</td></tr>') + '</tbody></table></div></div>' +
        '</div>';
      main.onclick = function (e) {
        if (e.target.closest('#dash-refresh')) { load(); return; }
        var goEl = e.target.closest('[data-go]');
        if (goEl) go('/' + goEl.getAttribute('data-go'));
      };
    } catch (e) {
      main.innerHTML = errorHtml(e.message || '看板数据加载失败', 'dash-retry');
      var rb = document.getElementById('dash-retry');
      if (rb) rb.onclick = load;
    }
  }
  await load();
}

async function renderStudentDashboard(main) {
  async function load() {
    main.innerHTML = loadingHtml('正在加载个人参赛概览…');
    try {
      var d = await api.get('/api/statistics/student');
      var open = d.openCompetitions || [];
      var openHtml = '';
      open.forEach(function (c) {
        openHtml += '<div class="comp-card">' +
          '<div class="comp-card-head"><div><div class="comp-name">' + esc(c.name) + '</div>' +
          '<div class="comp-code">' + esc(c.type || '') + ' · 剩余名额 ' + esc(c.quotaLeft) + '</div></div>' + badge('报名中') + '</div>' +
          '<div class="comp-meta"><div>报名截止：<b>' + fmt(c.signupEnd) + '</b></div><div>类型：<b>' + esc(c.type || '—') + '</b></div></div>' +
          '<div class="comp-foot"><span class="muted small">可在“竞赛报名”中查看详情并提交报名</span>' +
          '<button type="button" class="btn btn-sm btn-primary" data-go="signup">去报名</button></div></div>';
      });
      if (!openHtml) openHtml = emptyHtml('当前没有可报名的竞赛，请关注后续通知');
      var recent = d.recentRegistrations || [];
      var recentHtml = '';
      recent.forEach(function (r) {
        recentHtml += '<tr><td><div class="cell-main">' + esc(r.projectName || '—') + '</div><div class="cell-sub">' + esc(r.code || '') + ' · ' + esc(r.competitionName || '') + '</div></td>' +
          '<td>' + badge(r.status) + '</td><td class="nowrap">' + fmt(r.signupTime) + '</td></tr>';
      });
      if (!recentHtml) recentHtml = '<tr><td colspan="3">' + emptyHtml('还没有报名记录，快去选择心仪的竞赛吧') + '</td></tr>';
      main.innerHTML =
        '<div class="page-head"><div><div class="page-title">首页看板</div>' +
        '<div class="page-desc">欢迎 ' + esc(App.user.realName || App.user.username) + '，以下是你个人的参赛概览与可报名竞赛</div></div>' +
        '<div class="page-actions"><a class="btn btn-sm" href="#/growth">' + icon('activity', 15) + '成长历程</a>' +
        '<a class="btn btn-sm btn-soft" href="#/ai">' + icon('sparkles', 15) + 'AI 助手</a></div></div>' +
        '<div class="stat-grid">' +
          statCard('我的报名项目', d.myRegistrationCount, 'trophy', '') +
          statCard('已提交材料', d.myMaterialCount, 'upload', 'cyan') +
          statCard('获奖项目', d.myAwardCount, 'award', 'amber') +
          statCard('成绩记录', d.myResultCount, 'star', 'green', d.myReturnedCount > 0 ? '有 ' + d.myReturnedCount + ' 项被退回补正' : '') +
        '</div>' +
        '<div class="card mt16"><div class="card-hd"><h3>当前可报名竞赛</h3><a class="btn btn-xs btn-ghost" href="#/signup">进入竞赛报名</a></div>' +
          '<div class="card-bd"><div class="comp-grid">' + openHtml + '</div></div></div>' +
        '<div class="card mt16"><div class="card-hd"><h3>最近报名记录</h3><a class="btn btn-xs btn-ghost" href="#/signup">查看全部</a></div>' +
          '<div class="table-wrap"><table class="table"><thead><tr><th>项目 / 竞赛</th><th>状态</th><th>报名时间</th></tr></thead><tbody>' +
          recentHtml + '</tbody></table></div></div>';
      main.onclick = function (e) {
        if (e.target.closest('#dash-refresh')) { load(); return; }
        var goEl = e.target.closest('[data-go]');
        if (goEl) go('/' + goEl.getAttribute('data-go'));
      };
    } catch (e) {
      main.innerHTML = errorHtml(e.message || '个人概览加载失败', 'sd-retry');
      var rb = document.getElementById('sd-retry');
      if (rb) rb.onclick = load;
    }
  }
  await load();
}

/* ---------------- 竞赛发布（管理员） ---------------- */
function trackRowHtml(t) {
  t = t || {};
  return '<div class="track-row" data-track-id="' + (t.id || '') + '" data-track-status="' + esc(t.status || '启用') + '" ' +
    'style="display:grid;grid-template-columns:1.2fr 1fr .7fr 1fr auto;gap:8px;margin-bottom:8px;align-items:center">' +
    '<input class="input" data-k="name" placeholder="赛道名称，如 高教主赛道" value="' + esc(t.name || '') + '">' +
    '<input class="input" data-k="groupName" placeholder="参赛组别，如 本科生创意组" value="' + esc(t.groupName || '') + '">' +
    '<input class="input" data-k="quota" type="number" min="1" placeholder="限额" value="' + esc(t.quota || '') + '">' +
    '<input class="input" data-k="weightTemplate" placeholder="权重模板" value="' + esc(t.weightTemplate || '标准五维权重') + '">' +
    '<button type="button" class="btn btn-xs btn-ghost" data-act="del-track" title="移除该赛道">' + icon('trash', 14) + '</button></div>';
}

PAGES.competitions = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问竞赛发布'); return; }
    var dd = dict();
    var st = { current: 1, size: 8, keyword: '', type: '', level: '', status: '' };

    function bindFilterHtml() {
      return '<div class="toolbar">' +
        '<div class="search-box">' + icon('search', 15) + '<input class="input" id="cp-kw" placeholder="搜索竞赛名称 / 编号" value="' + esc(st.keyword) + '"></div>' +
        '<select class="select" id="cp-type"><option value="">全部类型</option>' +
          (dd.competitionTypes || []).map(function (t) { return '<option value="' + esc(t) + '"' + (st.type === t ? ' selected' : '') + '>' + esc(t) + '</option>'; }).join('') + '</select>' +
        '<select class="select" id="cp-level"><option value="">全部级别</option>' +
          (dd.competitionLevels || []).map(function (t) { return '<option value="' + esc(t) + '"' + (st.level === t ? ' selected' : '') + '>' + esc(t) + '</option>'; }).join('') + '</select>' +
        '<select class="select" id="cp-status"><option value="">全部状态</option>' +
          (dd.competitionStatusList || []).map(function (t) { return '<option value="' + esc(t) + '"' + (st.status === t ? ' selected' : '') + '>' + esc(t) + '</option>'; }).join('') + '</select>' +
        '<button type="button" class="btn btn-primary btn-sm" id="cp-search">' + icon('search', 14) + '查询</button>' +
        '<button type="button" class="btn btn-sm" id="cp-reset">重置</button>' +
        '<div class="grow"></div>' +
        '<button type="button" class="btn btn-primary btn-sm" id="cp-add">' + icon('plus', 14) + '发布竞赛</button>' +
      '</div>';
    }

    function rowsHtml(records) {
      if (!records.length) return '<tr><td colspan="8">' + emptyHtml('暂无竞赛批次，点击“发布竞赛”创建第一个批次') + '</td></tr>';
      return records.map(function (c) {
        var quotaUsed = Number(c.registeredCount) || 0;
        var quotaTotal = Number(c.quota) || 0;
        var pct = quotaTotal > 0 ? Math.min(100, Math.round(quotaUsed / quotaTotal * 100)) : 0;
        return '<tr>' +
          '<td><div class="cell-main">' + esc(c.code) + '</div><div class="cell-sub">' + esc(c.year || '') + ' 年</div></td>' +
          '<td><div class="cell-main">' + esc(c.name) + '</div><div class="cell-sub">' + esc(c.type) + ' · ' + esc(c.level) + '</div></td>' +
          '<td class="nowrap"><div class="small">报名 ' + fmt(c.signupStart) + ' ~ ' + fmt(c.signupEnd) + '</div>' +
            '<div class="cell-sub">材料截止 ' + fmt(c.submitDeadline) + '</div></td>' +
          '<td style="min-width:120px"><div class="small"><b>' + quotaUsed + '</b> / ' + quotaTotal + '</div>' +
            '<div class="quota-bar"><i style="width:' + pct + '%"></i></div></td>' +
          '<td class="text-center">' + esc(c.trackCount || 0) + '</td>' +
          '<td>' + badge(c.status) + '</td>' +
          '<td class="small nowrap">' + (c.organizer ? esc(c.organizer) : '<span class="muted">—</span>') + '</td>' +
          '<td><div class="act">' +
            '<button type="button" class="btn btn-xs" data-act="detail" data-id="' + c.id + '">详情</button>' +
            '<button type="button" class="btn btn-xs" data-act="edit" data-id="' + c.id + '">编辑</button>' +
            '<button type="button" class="btn btn-xs" data-act="status" data-id="' + c.id + '">状态</button>' +
            '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + c.id + '">删除</button>' +
          '</div></td></tr>';
      }).join('');
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var pd = await api.get('/api/competitions?' + qs(st));
        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">竞赛发布</div>' +
          '<div class="page-desc">发布竞赛批次并配置赛道、名额与材料提交截止时间；状态沿“筹备中 → 报名中 → 已满 → 评审中 → 已公示 → 已结束”流转</div></div></div>' +
          '<div class="card"><div class="toolbar">' + bindFilterHtml().replace(/^<div class="toolbar">|<\/div>$/g, '') + '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
          '<th>竞赛编号</th><th>竞赛名称</th><th>报名 / 材料截止</th><th>名额进度</th><th class="text-center">赛道数</th><th>状态</th><th>主办单位</th><th>操作</th>' +
          '</tr></thead><tbody>' + rowsHtml(pd.records || []) + '</tbody></table></div>' +
          pagerHtml(pd, '个竞赛') + '</div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        bind();
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '竞赛列表加载失败', 'cp-retry');
        var rb = document.getElementById('cp-retry');
        if (rb) rb.onclick = load;
      }
    }

    function openForm(record, tracks) {
      var isEdit = !!record;
      var c = record || {};
      var dd2 = dict();
      var typeOpts = dd2.competitionTypes || [];
      var levelOpts = dd2.competitionLevels || [];
      var tpl = tracks && tracks.length ? tracks : [{ name: '高教主赛道', groupName: '本科生创意组', quota: '', weightTemplate: '标准五维权重' }];
      var html = '<form id="cp-form" autocomplete="off"><div class="form-grid">' +
        field('竞赛名称', inputHtml('f-name', 'name', c.name || '', { placeholder: '请输入竞赛名称（不少于 4 个字）', required: true }), { full: true, req: true }) +
        field('竞赛类型', selectHtml('f-type', 'type', typeOpts, c.type || typeOpts[0], { placeholder: '请选择类型', required: true }), { req: true }) +
        field('赛事级别', selectHtml('f-level', 'level', levelOpts, c.level || levelOpts[0], { placeholder: '请选择级别', required: true }), { req: true }) +
        field('年度', inputHtml('f-year', 'year', c.year || String(new Date().getFullYear()), { placeholder: '如 2026' })) +
        field('主办单位', inputHtml('f-organizer', 'organizer', c.organizer || '创新创业学院', { placeholder: '主办单位' })) +
        field('竞赛开始时间', '<input class="input" type="datetime-local" id="f-startTime" name="startTime" value="' + esc(toInputTime(c.startTime) || localDateTime(0, 9)) + '" required>', { req: true }) +
        field('竞赛结束时间', '<input class="input" type="datetime-local" id="f-endTime" name="endTime" value="' + esc(toInputTime(c.endTime) || localDateTime(10, 18)) + '" required>', { req: true }) +
        field('报名开始时间', '<input class="input" type="datetime-local" id="f-signupStart" name="signupStart" value="' + esc(toInputTime(c.signupStart) || localDateTime(0, 9)) + '" required>', { req: true }) +
        field('报名截止时间', '<input class="input" type="datetime-local" id="f-signupEnd" name="signupEnd" value="' + esc(toInputTime(c.signupEnd) || localDateTime(5, 18)) + '" required>', { req: true }) +
        field('材料提交截止时间', '<input class="input" type="datetime-local" id="f-submitDeadline" name="submitDeadline" value="' + esc(toInputTime(c.submitDeadline) || localDateTime(7, 18)) + '" required>', { req: true, hint: '超过该时间后学生将无法上传、覆盖或删除材料' }) +
        field('报名名额上限', inputHtml('f-quota', 'quota', c.quota === undefined ? 50 : c.quota, { type: 'number', min: 1, required: true }), { req: true, hint: '名额报满后系统自动将竞赛置为“已满”并关闭报名' }) +
        field('参赛要求', textareaHtml('f-requirement', 'requirement', c.requirement || '以团队形式报名，团队 3—15 人，指导教师不超过 3 人', { rows: 2 }), { full: true }) +
        field('公假说明', textareaHtml('f-leaveNote', 'leaveNote', c.leaveNote || '参赛学生凭报名记录按学校规定办理公假手续', { rows: 2 }), { full: true }) +
        field('竞赛简介', textareaHtml('f-description', 'description', c.description || '', { rows: 3, placeholder: '简要说明竞赛背景、目标与赛程安排' }), { full: true }) +
        '</div>' +
        '<div class="section-title mt12" style="display:flex;align-items:center;justify-content:space-between">赛道配置（至少 1 条）' +
          '<button type="button" class="btn btn-xs btn-soft" id="track-add">' + icon('plus', 12) + '添加赛道</button></div>' +
        '<div id="track-rows">' + tpl.map(function (t) { return trackRowHtml(t); }).join('') + '</div>' +
        '<div class="step-hint">' + icon('info', 14) + '<span>每个赛道可配置参赛组别与限额；编辑时删除已被项目报名的赛道不会真正移除。</span></div>' +
        '</form>';

      showModal({
        title: isEdit ? '编辑竞赛 · ' + (c.code || '') : '发布竞赛',
        width: 'lg',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button>' +
          '<button type="button" class="btn btn-primary" id="cp-save">' + (isEdit ? '保存修改' : '发布竞赛') + '</button>',
        onMount: function (modal, close) {
          modal.querySelector('#track-add').onclick = function () {
            var wrap = modal.querySelector('#track-rows');
            var div = document.createElement('div');
            div.innerHTML = trackRowHtml({});
            wrap.appendChild(div.firstChild);
          };
          modal.querySelector('#track-rows').addEventListener('click', function (e) {
            var del = e.target.closest('[data-act="del-track"]');
            if (del) {
              var row = del.closest('.track-row');
              if (modal.querySelectorAll('.track-row').length <= 1) { toast('至少保留一条赛道配置', 'warn'); return; }
              row.parentNode.removeChild(row);
            }
          });
          var saveBtn = modal.querySelector('#cp-save');
          async function save() {
            var form = modal.querySelector('#cp-form');
            var v = formValues(form);
            if (!v.name || v.name.length < 4) { toast('竞赛名称不少于 4 个字', 'error'); return; }
            if (!v.startTime || !v.endTime || !v.signupStart || !v.signupEnd || !v.submitDeadline) { toast('请完整填写竞赛与报名时间', 'error'); return; }
            if (!v.quota || v.quota < 1) { toast('报名名额上限至少为 1', 'error'); return; }
            var tracks = [];
            modal.querySelectorAll('#track-rows .track-row').forEach(function (row) {
              var name = row.querySelector('[data-k="name"]').value.trim();
              var groupName = row.querySelector('[data-k="groupName"]').value.trim();
              if (!name && !groupName) return;
              if (!name || !groupName) { tracks.push({ __bad: true }); return; }
              var t = {
                name: name, groupName: groupName, quota: Number(row.querySelector('[data-k="quota"]').value) || 1,
                weightTemplate: row.querySelector('[data-k="weightTemplate"]').value.trim() || '标准五维权重',
                status: row.getAttribute('data-track-status') || '启用'
              };
              var tid = row.getAttribute('data-track-id');
              if (tid) t.id = Number(tid);
              tracks.push(t);
            });
            if (!tracks.length) { toast('请至少配置一条赛道（赛道名称与组别必填）', 'error'); return; }
            if (tracks.some(function (t) { return t.__bad; })) { toast('赛道名称与参赛组别必须同时填写', 'error'); return; }
            v.tracks = tracks;
            delete v.__bad;
            setBtnLoading(saveBtn, true, isEdit ? '保存中…' : '发布中…');
            try {
              if (isEdit) await api.put('/api/competitions/' + c.id, v);
              else await api.post('/api/competitions', v);
              toast(isEdit ? '竞赛信息已更新' : '竞赛发布成功（初始状态：筹备中）', 'success');
              close();
              load();
            } catch (err) {
              toast(err.message || '保存失败', 'error');
            } finally {
              setBtnLoading(saveBtn, false);
            }
          }
          saveBtn.onclick = save;
          form.onsubmit = function (e) { e.preventDefault(); save(); };
        }
      });
    }

    function bind() {
      main.onclick = async function (e) {
        if (e.target.closest('#cp-search')) {
          st.keyword = (document.getElementById('cp-kw').value || '').trim();
          st.type = document.getElementById('cp-type').value;
          st.level = document.getElementById('cp-level').value;
          st.status = document.getElementById('cp-status').value;
          st.current = 1; load(); return;
        }
        if (e.target.closest('#cp-reset')) {
          st = { current: 1, size: 8, keyword: '', type: '', level: '', status: '' }; load(); return;
        }
        if (e.target.closest('#cp-add')) { openForm(null, null); return; }
        var act = e.target.closest('[data-act]');
        if (!act) return;
        var id = act.getAttribute('data-id');
        var type = act.getAttribute('data-act');
        if (type === 'detail') {
          try {
            var comp = await api.get('/api/competitions/' + id);
            var tracks = await api.get('/api/competitions/' + id + '/tracks');
            var trHtml = tracks.length ? '<table class="table"><thead><tr><th>赛道名称</th><th>参赛组别</th><th>限额</th><th>权重模板</th><th>状态</th></tr></thead><tbody>' +
              tracks.map(function (t) {
                return '<tr><td>' + esc(t.name) + '</td><td>' + esc(t.groupName) + '</td><td>' + esc(t.quota) + '</td><td>' + esc(t.weightTemplate || '—') + '</td><td>' + badge(t.status || '启用') + '</td></tr>';
              }).join('') + '</tbody></table>' : emptyHtml('该竞赛尚未配置赛道');
            showModal({
              title: '竞赛详情 · ' + comp.code,
              width: 'lg',
              html: '<div class="kv-grid">' +
                kvHtml('竞赛名称', esc(comp.name)) + kvHtml('状态', badge(comp.status)) +
                kvHtml('类型 / 级别', esc(comp.type) + ' · ' + esc(comp.level)) + kvHtml('年度 / 主办单位', esc(comp.year || '—') + ' · ' + esc(comp.organizer || '—')) +
                kvHtml('竞赛时间', fmt(comp.startTime) + ' ~ ' + fmt(comp.endTime)) + kvHtml('报名时间', fmt(comp.signupStart) + ' ~ ' + fmt(comp.signupEnd)) +
                kvHtml('材料提交截止', fmt(comp.submitDeadline)) + kvHtml('名额（已报 / 上限）', esc(comp.registeredCount) + ' / ' + esc(comp.quota) + '（剩余 ' + esc(comp.quotaLeft) + '）') +
                kvHtml('参赛要求', esc(comp.requirement || '—'), true) + kvHtml('公假说明', esc(comp.leaveNote || '—'), true) + kvHtml('竞赛简介', esc(comp.description || '—'), true) +
                '</div><div class="section-title mt16">赛道配置（' + tracks.length + ' 条）</div><div class="table-wrap">' + trHtml + '</div>',
              footer: '<button type="button" class="btn" data-modal-close>关闭</button>'
            });
          } catch (err) { toast(err.message, 'error'); }
          return;
        }
        if (type === 'edit') {
          try {
            var rec = await api.get('/api/competitions/' + id);
            var tk = await api.get('/api/competitions/' + id + '/tracks');
            openForm(rec, tk);
          } catch (err) { toast(err.message, 'error'); }
          return;
        }
        if (type === 'status') {
          try {
            var cur = await api.get('/api/competitions/' + id);
            var flow = (dict().projectFlow || {})[cur.status] || [];
            if (!flow.length) { toast('当前状态“' + cur.status + '”已是终态，无可流转状态', 'warn'); return; }
            showModal({
              title: '调整竞赛状态 · ' + cur.code,
              width: 'sm',
              html: '<div class="step-hint mb12">' + icon('info', 14) + '<span>当前状态：' + badge(cur.status) + '，状态仅可按流程顺序流转，禁止越级。</span></div>' +
                field('目标状态', selectHtml('st-status', 'status', flow, flow[0], { required: true }), { req: true }) +
                '<div class="field mt12"><label>竞赛</label><div class="small muted">' + esc(cur.name) + '</div></div>',
              footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="st-save">确认流转</button>',
              onMount: function (modal, close) {
                var btn = modal.querySelector('#st-save');
                btn.onclick = async function () {
                  var target = modal.querySelector('#st-status').value;
                  setBtnLoading(btn, true, '流转中…');
                  try {
                    await api.put('/api/competitions/' + id + '/status', { status: target });
                    toast('竞赛状态已变更为“' + target + '”', 'success');
                    close(); load();
                  } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
                };
              }
            });
          } catch (err) { toast(err.message, 'error'); }
          return;
        }
        if (type === 'del') {
          var ok = await confirmDialog('确定删除该竞赛批次吗？若已存在报名项目将无法删除。', { title: '删除竞赛', okText: '删除', danger: true });
          if (!ok) return;
          try {
            await api.del('/api/competitions/' + id);
            toast('竞赛已删除', 'success');
            load();
          } catch (err) { toast(err.message, 'error'); }
        }
      };
    }
    await load();
  }
};

/* ---------------- 报名管理（管理员） ---------------- */
function memberRowHtml(m, dd) {
  m = m || {};
  dd = dd || dict();
  return '<div class="member-row" style="display:grid;grid-template-columns:1fr .9fr .9fr 1.2fr auto;gap:8px;margin-bottom:8px;align-items:center">' +
    '<input class="input" data-k="name" placeholder="成员姓名" value="' + esc(m.name || '') + '">' +
    '<input class="input" data-k="studentNo" placeholder="学号" value="' + esc(m.studentNo || '') + '">' +
    '<select class="select" data-k="role">' + (dd.memberRoles || ['项目负责人', '技术研发', '市场运营', '财务管理', '视觉设计', '资料研究']).map(function (r) {
      return '<option value="' + esc(r) + '"' + ((m.role || '技术研发') === r ? ' selected' : '') + '>' + esc(r) + '</option>';
    }).join('') + '</select>' +
    '<input class="input" data-k="duty" placeholder="分工说明" value="' + esc(m.duty || '') + '">' +
    '<button type="button" class="btn btn-xs btn-ghost" data-act="del-member" title="移除成员">' + icon('trash', 14) + '</button></div>';
}
function collectMembers(modal, selector) {
  var members = [];
  modal.querySelectorAll(selector + ' .member-row').forEach(function (row) {
    var name = row.querySelector('[data-k="name"]').value.trim();
    var studentNo = row.querySelector('[data-k="studentNo"]').value.trim();
    var role = row.querySelector('[data-k="role"]').value;
    var duty = row.querySelector('[data-k="duty"]').value.trim();
    if (!name && !studentNo) return;
    members.push({ name: name, studentNo: studentNo, role: role, duty: duty });
  });
  return members;
}

PAGES.registrations = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问报名管理'); return; }
    var dd = dict();
    var comps = [];
    try { comps = await fetchAllCompetitions(); } catch (e) { /* 忽略下拉加载失败 */ }
    var st = { current: 1, size: 8, keyword: '', competitionId: '', status: '', college: '' };

    async function showDetail(id) {
      try {
        var reg = await api.get('/api/registrations/' + id);
        var members = await api.get('/api/registrations/' + id + '/members').catch(function () { return []; });
        var mats = await api.get('/api/materials/registration/' + id).catch(function () { return []; });
        var revs = await api.get('/api/form-reviews/by-registration/' + id).catch(function () { return []; });
        var memHtml = members.length ? '<table class="table"><thead><tr><th>姓名</th><th>学号</th><th>角色</th><th>分工</th><th>加入时间</th></tr></thead><tbody>' +
          members.map(function (m) {
            return '<tr><td><b>' + esc(m.name) + '</b></td><td>' + esc(m.studentNo || '—') + '</td><td>' + esc(m.role || '—') + '</td><td>' + esc(m.duty || '—') + '</td><td class="nowrap">' + fmt(m.joinTime) + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('暂无团队成员');
        var matHtml = mats.length ? '<table class="table"><thead><tr><th>材料类型</th><th>文件名</th><th>版本</th><th>状态</th><th>上传时间</th><th>操作</th></tr></thead><tbody>' +
          mats.map(function (m) {
            return '<tr><td>' + esc(m.materialTypeName || m.materialType) + '</td><td>' + esc(m.originalName || m.fileName) + '</td><td>v' + esc(m.version) + '</td>' +
              '<td>' + badge(m.status) + '</td><td class="nowrap">' + fmt(m.uploadTime) + '</td>' +
              '<td><button type="button" class="btn btn-xs" data-dl-id="' + m.id + '" data-dl-name="' + esc(m.originalName || m.fileName || 'material') + '">下载</button></td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('该项目尚未提交材料');
        var revHtml = revs.length ? '<table class="table"><thead><tr><th>审查编号</th><th>结论</th><th>缺交 / 不合格 / 退回</th><th>规则提示与意见</th><th>审查时间</th></tr></thead><tbody>' +
          revs.map(function (r) {
            return '<tr><td class="nowrap">' + esc(r.reviewNo) + '</td><td>' + badge(r.conclusion) + '</td>' +
              '<td class="nowrap">' + esc(r.missingCount) + ' / ' + esc(r.invalidCount) + ' / ' + esc(r.returnCount) + '</td>' +
              '<td class="small">' + esc(r.ruleTips || '—') + (r.opinion ? '<br>意见：' + esc(r.opinion) : '') + '</td>' +
              '<td class="nowrap">' + fmt(r.reviewTime) + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('暂无形式审查记录');
        showModal({
          title: '报名详情 · ' + reg.code,
          width: 'xl',
          html: '<div class="kv-grid">' +
            kvHtml('项目名称', esc(reg.projectName)) + kvHtml('当前状态', badge(reg.status)) +
            kvHtml('所属竞赛', esc(reg.competitionName || '—')) + kvHtml('赛道 / 组别', esc(reg.track || '—') + ' / ' + esc(reg.groupName || '—')) +
            kvHtml('团队名称', esc(reg.teamName || '—')) + kvHtml('所属学院', esc(reg.college || '—')) +
            kvHtml('项目负责人', esc(reg.leaderName || '—')) + kvHtml('指导教师', esc(reg.advisor || '—')) +
            kvHtml('团队人数 / 阶段', esc(reg.teamSize) + ' 人 · ' + esc(reg.stage || '—')) + kvHtml('联系方式', esc(reg.contactPhone || '—')) +
            kvHtml('报名账号', esc(reg.userUsername || '—')) + kvHtml('报名时间', fmt(reg.signupTime)) +
            kvHtml('最终得分 / 名次 / 奖项', esc(reg.finalScore === null || reg.finalScore === undefined ? '—' : reg.finalScore) +
              (reg.rankNo ? ' · 第 ' + reg.rankNo + ' 名' : '') + (reg.awardLevel ? ' · ' + esc(reg.awardLevel) : '')) +
            kvHtml('退回补正次数', esc(reg.returnCount || 0) + ' / ' + esc((dict().limits || {}).maxReturnCount || 3)) +
            kvHtml('项目简介', esc(reg.intro || '—'), true) +
          '</div>' +
          '<div class="section-title mt16">团队成员（' + members.length + ' 人）</div><div class="table-wrap">' + memHtml + '</div>' +
          '<div class="section-title mt16">已提交材料（' + mats.length + ' 份）</div><div class="table-wrap">' + matHtml + '</div>' +
          '<div class="section-title mt16">形式审查记录（' + revs.length + ' 条）</div><div class="table-wrap">' + revHtml + '</div>',
          footer: '<button type="button" class="btn" data-modal-close>关闭</button>',
          onMount: function (modal) {
            modal.addEventListener('click', function (e) {
              var b = e.target.closest('[data-dl-id]');
              if (b) downloadFile('/api/materials/' + b.getAttribute('data-dl-id') + '/download', b.getAttribute('data-dl-name'));
            });
          }
        });
      } catch (err) { toast(err.message || '加载详情失败', 'error'); }
    }

    async function openEdit(id) {
      try {
        var reg = await api.get('/api/registrations/' + id);
        if (reg.status !== '待审查' && reg.status !== '审查退回') {
          toast('仅“待审查”或“审查退回”状态可修改报名信息', 'warn'); return;
        }
        var members = await api.get('/api/registrations/' + id + '/members').catch(function () { return []; });
        if (!members.length) for (var i = 0; i < (reg.teamSize || 3); i++) members.push({ name: i === 0 ? reg.leaderName : '', studentNo: '', role: i === 0 ? '项目负责人' : '技术研发', duty: '' });
        var dd2 = dict();
        var html = '<form id="reg-form" autocomplete="off"><div class="form-grid">' +
          field('项目名称', inputHtml('r-name', 'projectName', reg.projectName, { required: true }), { req: true }) +
          field('团队名称', inputHtml('r-team', 'teamName', reg.teamName || '', {})) +
          field('赛道', inputHtml('r-track', 'track', reg.track || '', { required: true }), { req: true }) +
          field('参赛组别', inputHtml('r-group', 'groupName', reg.groupName || '', { required: true }), { req: true }) +
          field('所属学院', selectHtml('r-college', 'college', dd2.colleges || FALLBACK_COLLEGES, reg.college, { required: true }), { req: true }) +
          field('项目负责人', inputHtml('r-leader', 'leaderName', reg.leaderName || '', { required: true }), { req: true }) +
          field('指导教师', inputHtml('r-advisor', 'advisor', reg.advisor || '', { placeholder: '多位教师用顿号分隔，最多 3 位' })) +
          field('团队人数', inputHtml('r-size', 'teamSize', reg.teamSize || 3, { type: 'number', min: 3, max: 15, required: true }), { req: true }) +
          field('联系方式', inputHtml('r-phone', 'contactPhone', reg.contactPhone || '', { placeholder: '手机号' })) +
          field('项目阶段', selectHtml('r-stage', 'stage', dd2.projectStages || [], reg.stage, { required: true }), { req: true }) +
          field('项目简介', textareaHtml('r-intro', 'intro', reg.intro || '', { rows: 4, maxlength: 2000, placeholder: '项目简介不少于 80 字' }), { full: true, req: true, hint: '当前需不少于 80 字；修改后项目将重新进入待审查状态' }) +
          '</div>' +
          '<div class="section-title mt12" style="display:flex;align-items:center;justify-content:space-between">团队成员（须与团队人数一致）' +
            '<button type="button" class="btn btn-xs btn-soft" id="reg-add-member">' + icon('plus', 12) + '添加成员</button></div>' +
          '<div id="reg-members">' + members.map(function (m) { return memberRowHtml(m, dd2); }).join('') + '</div>' +
          '<input type="hidden" name="competitionId" value="' + (reg.competitionId || '') + '">' +
          '<input type="hidden" name="trackId" value="' + (reg.trackId || '') + '">' +
          '</form>';
        showModal({
          title: '修改报名信息 · ' + reg.code,
          width: 'xl',
          html: html,
          footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="reg-save">保存修改</button>',
          onMount: function (modal, close) {
            modal.querySelector('#reg-add-member').onclick = function () {
              var wrap = modal.querySelector('#reg-members');
              var div = document.createElement('div');
              div.innerHTML = memberRowHtml({ role: '技术研发' }, dd2);
              wrap.appendChild(div.firstChild);
              modal.querySelector('#r-size').value = wrap.querySelectorAll('.member-row').length;
            };
            modal.querySelector('#reg-members').addEventListener('click', function (e) {
              var del = e.target.closest('[data-act="del-member"]');
              if (del) {
                var row = del.closest('.member-row');
                if (row.parentNode.querySelectorAll('.member-row').length <= 3) { toast('团队至少 3 人，不能继续移除', 'warn'); return; }
                row.parentNode.removeChild(row);
                modal.querySelector('#r-size').value = row.parentNode.querySelectorAll('.member-row').length;
              }
            });
            var saveBtn = modal.querySelector('#reg-save');
            saveBtn.onclick = async function () {
              var v = formValues(modal.querySelector('#reg-form'));
              var mem = collectMembers(modal, '#reg-members');
              if (!v.projectName || v.projectName.length < 4) { toast('项目名称不少于 4 个字', 'error'); return; }
              if (!v.intro || v.intro.length < 80) { toast('项目简介不少于 80 个字', 'error'); return; }
              if (!v.teamSize || v.teamSize < 3 || v.teamSize > 15) { toast('团队人数须在 3—15 人之间', 'error'); return; }
              if (mem.length !== v.teamSize) { toast('团队成员数量（' + mem.length + '）须与团队人数（' + v.teamSize + '）一致', 'error'); return; }
              if (mem.some(function (m) { return !m.name; })) { toast('请填写全部成员姓名', 'error'); return; }
              v.members = mem;
              setBtnLoading(saveBtn, true, '保存中…');
              try {
                await api.put('/api/registrations/' + id, v);
                toast('报名信息已更新，项目重新进入待审查', 'success');
                close(); load();
              } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(saveBtn, false); }
            };
          }
        });
      } catch (err) { toast(err.message, 'error'); }
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var pd = await api.get('/api/registrations?' + qs(st));
        var rows = (pd.records || []).map(function (r) {
          return '<tr>' +
            '<td><div class="cell-main">' + esc(r.code) + '</div><div class="cell-sub">' + fmt(r.signupTime) + '</div></td>' +
            '<td><div class="cell-main">' + esc(r.projectName) + '</div><div class="cell-sub">' + esc(r.teamName || '—') + '</div></td>' +
            '<td class="small">' + esc(r.competitionName || '—') + '</td>' +
            '<td class="small">' + esc(r.track || '—') + '<br><span class="muted">' + esc(r.groupName || '') + '</span></td>' +
            '<td class="small">' + esc(r.college || '—') + '</td>' +
            '<td class="small">' + esc(r.leaderName || '—') + '<br><span class="muted">' + esc(r.advisor || '无指导教师') + '</span></td>' +
            '<td class="text-center">' + esc(r.teamSize) + '</td>' +
            '<td class="small nowrap">' + esc(r.stage || '—') + '</td>' +
            '<td>' + badge(r.status) + (r.returnCount > 0 ? '<div class="cell-sub">退回 ' + r.returnCount + ' 次</div>' : '') + '</td>' +
            '<td class="text-center">' + esc(r.materialCount || 0) + '</td>' +
            '<td><div class="act">' +
              '<button type="button" class="btn btn-xs" data-act="detail" data-id="' + r.id + '">详情</button>' +
              ((r.status === '待审查' || r.status === '审查退回') ? '<button type="button" class="btn btn-xs" data-act="edit" data-id="' + r.id + '">编辑</button>' : '') +
              '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + r.id + '">删除</button>' +
            '</div></td></tr>';
        }).join('');
        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">报名管理</div>' +
          '<div class="page-desc">查看全部参赛项目与团队成员，支持按竞赛、状态、学院筛选；进入评审环节的项目不可删除</div></div></div>' +
          '<div class="card"><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="rg-kw" placeholder="项目名称 / 编号 / 负责人" value="' + esc(st.keyword) + '"></div>' +
            compSelectHtml('rg-comp', comps, st.competitionId) +
            '<select class="select" id="rg-status"><option value="">全部状态</option>' +
              (dd.registrationStatusList || []).map(function (s) { return '<option value="' + esc(s) + '"' + (st.status === s ? ' selected' : '') + '>' + esc(s) + '</option>'; }).join('') + '</select>' +
            '<select class="select" id="rg-college"><option value="">全部学院</option>' +
              (dd.colleges || FALLBACK_COLLEGES).map(function (s) { return '<option value="' + esc(s) + '"' + (st.college === s ? ' selected' : '') + '>' + esc(s) + '</option>'; }).join('') + '</select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="rg-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="rg-reset">重置</button>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>报名编号</th><th>项目 / 团队</th><th>所属竞赛</th><th>赛道 / 组别</th><th>学院</th><th>负责人 / 指导教师</th>' +
            '<th class="text-center">人数</th><th>阶段</th><th>状态</th><th class="text-center">材料</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="11">' + emptyHtml('暂无报名记录') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(pd, '个报名项目') + '</div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        main.onclick = async function (e) {
          if (e.target.closest('#rg-search')) {
            st.keyword = document.getElementById('rg-kw').value.trim();
            st.competitionId = document.getElementById('rg-comp').value;
            st.status = document.getElementById('rg-status').value;
            st.college = document.getElementById('rg-college').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#rg-reset')) {
            st = { current: 1, size: 8, keyword: '', competitionId: '', status: '', college: '' }; load(); return;
          }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var id = act.getAttribute('data-id');
          var t = act.getAttribute('data-act');
          if (t === 'detail') { showDetail(id); return; }
          if (t === 'edit') { openEdit(id); return; }
          if (t === 'del') {
            var ok = await confirmDialog('确定删除该报名项目吗？将同步清理其团队成员、已上传材料与审查记录，且不可恢复。', { title: '删除报名', okText: '删除', danger: true });
            if (!ok) return;
            try {
              await api.del('/api/registrations/' + id);
              toast('报名项目已删除', 'success'); load();
            } catch (err) { toast(err.message, 'error'); }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '报名列表加载失败', 'rg-retry');
        var rb = document.getElementById('rg-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 资料提取（管理员批量导出与查看） ---------------- */
PAGES.archive = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问资料提取'); return; }
    var dd = dict();
    var comps = [];
    try { comps = await fetchAllCompetitions(); } catch (e) { /* ignore */ }
    var st = { current: 1, size: 8, keyword: '', competitionId: '', materialType: '', status: '' };

    async function load() {
      main.innerHTML = loadingHtml('正在加载参赛材料…');
      try {
        var pd = await api.get('/api/materials?' + qs(st));
        var rows = (pd.records || []).map(function (m) {
          return '<tr>' +
            '<td><div class="cell-main">' + esc(m.registrationCode || '—') + '</div><div class="cell-sub">' + esc(m.studentName || '—') + '</div></td>' +
            '<td><div class="cell-main">' + esc(m.projectName || '—') + '</div><div class="cell-sub">' + esc(m.competitionName || '') + '</div></td>' +
            '<td>' + badge(m.materialTypeName || m.materialType) + '</td>' +
            '<td><div class="cell-main" style="font-weight:500">' + esc(m.originalName || m.fileName) + '</div>' +
              '<div class="cell-sub">.' + esc(m.fileExt || '') + ' · ' + fileSize(m.fileSize) + '</div></td>' +
            '<td class="text-center">v' + esc(m.version) + '</td>' +
            '<td class="nowrap small">' + fmt(m.uploadTime) + '</td>' +
            '<td>' + badge(m.status) + (m.reviewComment ? '<div class="cell-sub">' + esc(m.reviewComment) + '</div>' : '') + '</td>' +
            '<td><div class="act">' +
              '<button type="button" class="btn btn-xs" data-act="download" data-id="' + m.id + '" data-name="' + esc(m.originalName || m.fileName) + '">' + icon('download', 12) + '下载</button>' +
              '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + m.id + '">删除</button>' +
            '</div></td></tr>';
        }).join('');
        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">资料提取</div>' +
          '<div class="page-desc">按竞赛、材料类型查看学生提交的商业计划书、参赛 PPT 与佐证材料，支持批量打包为 ZIP 导出归档</div></div>' +
          '<div class="page-actions"><button type="button" class="btn btn-primary" id="ar-export">' + icon('download', 15) + '批量导出 ZIP</button></div></div>' +
          '<div class="card"><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="ar-kw" placeholder="项目名称 / 报名编号 / 文件名" value="' + esc(st.keyword) + '"></div>' +
            compSelectHtml('ar-comp', comps, st.competitionId) +
            '<select class="select" id="ar-type"><option value="">全部材料类型</option>' +
              (dd.materialTypes || []).map(function (t) {
                return '<option value="' + esc(t) + '"' + (st.materialType === t ? ' selected' : '') + '>' + esc((dd.materialTypeNames || {})[t] || t) + '</option>';
              }).join('') + '</select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="ar-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="ar-reset">重置</button>' +
            '<div class="grow"></div>' +
            '<span class="muted small">批量导出将按当前筛选条件打包全部已提交材料</span>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>报名编号 / 学生</th><th>项目 / 竞赛</th><th>材料类型</th><th>文件</th><th class="text-center">版本</th><th>上传时间</th><th>审核状态</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="8">' + emptyHtml('当前筛选条件下暂无材料') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(pd, '份材料') + '</div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        main.onclick = async function (e) {
          if (e.target.closest('#ar-search')) {
            st.keyword = document.getElementById('ar-kw').value.trim();
            st.competitionId = document.getElementById('ar-comp').value;
            st.materialType = document.getElementById('ar-type').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#ar-reset')) {
            st = { current: 1, size: 8, keyword: '', competitionId: '', materialType: '', status: '' }; load(); return;
          }
          if (e.target.closest('#ar-export')) {
            var q = qs({ competitionId: st.competitionId, materialType: st.materialType, keyword: st.keyword, status: st.status });
            if (!st.competitionId && !st.materialType && !st.keyword) {
              var okAll = await confirmDialog('当前未设置筛选条件，将导出全部竞赛的全部参赛材料，是否继续？', { title: '批量导出确认', okText: '导出全部' });
              if (!okAll) return;
            }
            downloadFile('/api/materials/export?' + q, '竞赛材料提取.zip');
            return;
          }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var id = act.getAttribute('data-id');
          if (act.getAttribute('data-act') === 'download') {
            downloadFile('/api/materials/' + id + '/download', act.getAttribute('data-name'));
          } else if (act.getAttribute('data-act') === 'del') {
            var ok = await confirmDialog('确定删除该材料文件吗？若已超过截止时间或竞赛进入评审阶段将禁止删除。', { title: '删除材料', okText: '删除', danger: true });
            if (!ok) return;
            try { await api.del('/api/materials/' + id); toast('材料已删除', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '材料列表加载失败', 'ar-retry');
        var rb = document.getElementById('ar-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 形式审查与智能查重（管理员） ---------------- */
PAGES.reviews = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问形式审查'); return; }
    var dd = dict();
    var comps = [];
    try { comps = await fetchAllCompetitions(); } catch (e) { /* ignore */ }
    var st = { tab: 'reviews', current: 1, size: 8, keyword: '', competitionId: '', conclusion: '', dupConclusion: '' };

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var bodyHtml = '';
        var pager = '';
        if (st.tab === 'reviews') {
          var pd = await api.get('/api/form-reviews?' + qs({
            current: st.current, size: st.size, keyword: st.keyword, competitionId: st.competitionId, conclusion: st.conclusion
          }));
          pager = pagerHtml(pd, '条审查记录');
          var rows = (pd.records || []).map(function (r) {
            return '<tr>' +
              '<td><div class="cell-main">' + esc(r.reviewNo) + '</div><div class="cell-sub">' + fmt(r.reviewTime) + '</div></td>' +
              '<td><div class="cell-main">' + esc(r.projectName || '—') + '</div><div class="cell-sub">' + esc(r.registrationCode || '') + ' · ' + esc(r.college || '') + '</div></td>' +
              '<td class="small">' + esc(r.competitionName || '—') + '</td>' +
              '<td>' + badge(r.conclusion) + '</td>' +
              '<td class="small nowrap">缺交 ' + esc(r.missingCount) + ' · 不合格 ' + esc(r.invalidCount) + '<br>退回 ' + esc(r.returnCount) + ' 次</td>' +
              '<td class="small">' + (r.dupConclusion ? badge(r.dupConclusion) + '<div class="cell-sub">相似度 ' + (r.dupSimilarity === null || r.dupSimilarity === undefined ? '—' : Number(r.dupSimilarity).toFixed(3)) + (r.dupTargetName ? ' · 对比：' + esc(r.dupTargetName) : '') + '</div>' : '<span class="muted">—</span>') + '</td>' +
              '<td class="small" style="max-width:240px"><div class="clamp2" title="' + esc(r.ruleTips || '') + '">' + esc(r.ruleTips || '—') + '</div></td>' +
              '<td class="small" style="max-width:160px"><div class="clamp2" title="' + esc(r.opinion || '') + '">' + esc(r.opinion || '—') + '</div></td>' +
              '<td><div class="act"><button type="button" class="btn btn-xs btn-soft" data-act="manual" data-reg="' + r.registrationId + '" data-project="' + esc(r.projectName || '') + '">人工复核</button></div></td>' +
            '</tr>';
          }).join('');
          bodyHtml = '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>审查编号 / 时间</th><th>项目 / 报名编号</th><th>竞赛</th><th>结论</th><th>项目规范</th><th>智能查重</th><th>规则提示</th><th>审查意见</th><th>操作</th>' +
            '</tr></thead><tbody>' + (rows || '<tr><td colspan="9">' + emptyHtml('暂无形式审查记录，选择竞赛后点击“一键审查”开始') + '</td></tr>') + '</tbody></table></div>';
        } else {
          var pd2 = await api.get('/api/dup-checks?' + qs({
            current: st.current, size: st.size, keyword: st.keyword, competitionId: st.competitionId, conclusion: st.dupConclusion
          }));
          pager = pagerHtml(pd2, '条查重记录');
          var rows2 = (pd2.records || []).map(function (r) {
            return '<tr>' +
              '<td class="small nowrap">' + fmt(r.scanTime) + '</td>' +
              '<td><div class="cell-main">' + esc(r.projectName || '—') + '</div><div class="cell-sub">' + esc(r.projectCode || '') + '</div></td>' +
              '<td><div class="cell-main">' + esc(r.targetName || '—') + '</div><div class="cell-sub">' + esc(r.targetCode || '') + '</div></td>' +
              '<td class="small">' + (r.jaccard === null || r.jaccard === undefined ? '—' : Number(r.jaccard).toFixed(3)) + '</td>' +
              '<td class="small">' + (r.simhash === null || r.simhash === undefined ? '—' : Number(r.simhash).toFixed(3)) + '</td>' +
              '<td><b>' + (r.similarity === null || r.similarity === undefined ? '—' : Number(r.similarity).toFixed(3)) + '</b></td>' +
              '<td>' + badge(r.conclusion) + '</td></tr>';
          }).join('');
          bodyHtml = '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>扫描时间</th><th>项目</th><th>对比项目</th><th>3-gram Jaccard</th><th>SimHash 相似度</th><th>综合相似度</th><th>查重结论</th>' +
            '</tr></thead><tbody>' + (rows2 || '<tr><td colspan="7">' + emptyHtml('暂无查重记录，选择竞赛后点击“重新查重”开始') + '</td></tr>') + '</tbody></table></div>';
        }

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">形式审查与智能查重</div>' +
          '<div class="page-desc">自动校验材料完整性、项目规范性与文本相似度（综合相似度 = 0.6×3-gram Jaccard + 0.4×SimHash，≥0.85 高度疑似重复，≥0.70 需人工复核）</div></div></div>' +
          '<div class="card">' +
            '<div class="toolbar">' +
              '<select class="select" id="rv-comp">' + '<option value="">选择竞赛（扫描必选）</option>' +
                comps.map(function (c) { return '<option value="' + c.id + '"' + (String(st.competitionId) === String(c.id) ? ' selected' : '') + '>' + esc(c.code + ' · ' + c.name + '（' + c.status + '）') + '</option>'; }).join('') + '</select>' +
              '<button type="button" class="btn btn-primary btn-sm" id="rv-scan">' + icon('check', 14) + '一键审查（含查重）</button>' +
              '<button type="button" class="btn btn-soft btn-sm" id="rv-dup">' + icon('refresh', 14) + '仅重新查重</button>' +
              '<div class="grow"></div>' +
              '<div class="search-box">' + icon('search', 15) + '<input class="input" id="rv-kw" placeholder="项目名称 / 编号" value="' + esc(st.keyword) + '"></div>' +
              (st.tab === 'reviews'
                ? '<select class="select" id="rv-conclusion"><option value="">全部结论</option>' +
                    ['通过', '退回补正', '不通过'].map(function (s) { return '<option value="' + s + '"' + (st.conclusion === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>'
                : '<select class="select" id="rv-dup-conclusion"><option value="">全部结论</option>' +
                    ['高度疑似重复', '需人工复核', '未发现重复'].map(function (s) { return '<option value="' + s + '"' + (st.dupConclusion === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>') +
              '<button type="button" class="btn btn-sm" id="rv-search">查询</button>' +
              '<button type="button" class="btn btn-sm" id="rv-reset">重置</button>' +
            '</div>' +
            '<div class="tabs" style="padding:0 18px;margin-bottom:0;border-bottom:1px solid var(--border)">' +
              '<button type="button" class="tab-btn' + (st.tab === 'reviews' ? ' active' : '') + '" data-act="tab" data-tab="reviews">形式审查记录</button>' +
              '<button type="button" class="tab-btn' + (st.tab === 'dup' ? ' active' : '') + '" data-act="tab" data-tab="dup">智能查重记录</button>' +
            '</div>' +
            bodyHtml + pager +
          '</div>';

        var curPd = st.tab === 'reviews' ? pd : pd2;
        bindPager(main, curPd, function (p) { st.current = p; load(); });
        main.onclick = async function (e) {
          var tabBtn = e.target.closest('[data-act="tab"]');
          if (tabBtn) { st.tab = tabBtn.getAttribute('data-tab'); st.current = 1; st.keyword = ''; load(); return; }
          if (e.target.closest('#rv-search')) {
            st.keyword = document.getElementById('rv-kw').value.trim();
            if (document.getElementById('rv-comp')) st.competitionId = document.getElementById('rv-comp').value;
            if (st.tab === 'reviews') st.conclusion = document.getElementById('rv-conclusion').value;
            else st.dupConclusion = document.getElementById('rv-dup-conclusion').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#rv-reset')) {
            st = { tab: st.tab, current: 1, size: 8, keyword: '', competitionId: '', conclusion: '', dupConclusion: '' }; load(); return;
          }
          if (e.target.closest('#rv-scan')) {
            var cid = document.getElementById('rv-comp').value;
            if (!cid) { toast('请先在上方选择要扫描的竞赛', 'warn'); return; }
            var ok = await confirmDialog('将对所选竞赛执行全量查重与自动形式审查：缺交材料或规范不合格的项目将自动退回补正（累计退回达 3 次将不通过），是否继续？', { title: '一键审查', okText: '开始扫描' });
            if (!ok) return;
            try {
              var res = await api.post('/api/form-reviews/scan?competitionId=' + cid);
              st.competitionId = cid;
              showModal({
                title: '智能形式审查完成',
                width: 'sm',
                html: '<div class="kv-grid">' +
                  kvHtml('竞赛', esc(res.competitionName || '—'), true) +
                  kvHtml('扫描项目数', esc(res.scanned)) + kvHtml('审查通过', badge('通过') + ' ' + esc(res.passed)) +
                  kvHtml('退回补正', badge('退回补正') + ' ' + esc(res.returned)) + kvHtml('审查不通过', badge('不通过') + ' ' + esc(res.rejected)) +
                '</div><div class="step-hint mt12">' + icon('info', 14) + '<span>审查结果已回写至报名项目与材料记录，被退回的项目可修改后重新提交，等待再次审查。</span></div>',
                footer: '<button type="button" class="btn btn-primary" data-modal-close>知道了</button>'
              });
              load();
            } catch (err) { toast(err.message, 'error'); }
            return;
          }
          if (e.target.closest('#rv-dup')) {
            var cid2 = document.getElementById('rv-comp').value;
            if (!cid2) { toast('请先在上方选择要查重的竞赛', 'warn'); return; }
            try {
              var list = await api.post('/api/dup-checks/scan?competitionId=' + cid2);
              st.competitionId = cid2; st.tab = 'dup'; st.current = 1;
              toast('查重扫描完成，命中需关注记录 ' + (list ? list.length : 0) + ' 条', 'success');
              load();
            } catch (err) { toast(err.message, 'error'); }
            return;
          }
          var manualBtn = e.target.closest('[data-act="manual"]');
          if (manualBtn) {
            var regId = manualBtn.getAttribute('data-reg');
            var pname = manualBtn.getAttribute('data-project');
            showModal({
              title: '人工复核 · ' + pname,
              width: 'sm',
              html: '<form id="rv-form" autocomplete="off">' +
                field('审查结论', selectHtml('rv-result', 'conclusion', ['通过', '退回补正', '不通过'], '通过', { required: true }), { req: true, hint: '人工结论将覆盖自动审查结果并同步报名项目状态' }) +
                field('审查意见', textareaHtml('rv-opinion', 'opinion', '', { rows: 3, placeholder: '请填写复核说明或需补正事项' }), { full: true }) +
                '</form>',
              footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="rv-save">提交人工复核</button>',
              onMount: function (modal, close) {
                var btn = modal.querySelector('#rv-save');
                btn.onclick = async function () {
                  var v = formValues(modal.querySelector('#rv-form'));
                  setBtnLoading(btn, true, '提交中…');
                  try {
                    await api.post('/api/form-reviews/manual', { registrationId: Number(regId), conclusion: v.conclusion, opinion: v.opinion || '' });
                    toast('人工复核结论已生效：' + v.conclusion, 'success');
                    close(); load();
                  } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
                };
              }
            });
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '审查数据加载失败', 'rv-retry');
        var rb = document.getElementById('rv-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};
