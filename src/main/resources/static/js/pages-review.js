/* ==========================================================================
 * 管理端页面（二）：评审专家、专家指派、评审打分、成绩与复核、成果库与转化、统计报表
 * 作者：wx
 * ========================================================================== */

/* ---------------- 评审专家库 ---------------- */
PAGES.experts = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问评审专家'); return; }
    var dd = dict();
    var st = { current: 1, size: 8, keyword: '', status: '', field: '' };

    function openForm(rec) {
      var e = rec || { name: '', unit: '', title: '副教授', field: '', sessions: 1, phone: '', email: '', status: '可用' };
      var html = '<form id="ex-form" autocomplete="off"><div class="form-grid">' +
        field('专家姓名', inputHtml('ex-name', 'name', e.name, { placeholder: '请输入专家姓名', required: true }), { req: true }) +
        field('所在单位', inputHtml('ex-unit', 'unit', e.unit, { placeholder: '如 计算机与人工智能学院' })) +
        field('职称', inputHtml('ex-title', 'title', e.title, { placeholder: '如 教授 / 副教授 / 高级工程师' })) +
        field('专业领域', inputHtml('ex-field', 'field', e.field, { placeholder: '如 人工智能、软件工程（顿号或逗号分隔）' })) +
        field('评审届次', inputHtml('ex-sessions', 'sessions', e.sessions === undefined ? 1 : e.sessions, { type: 'number', min: 0 })) +
        field('联系电话', inputHtml('ex-phone', 'phone', e.phone, { placeholder: '手机号' })) +
        field('电子邮箱', inputHtml('ex-email', 'email', e.email, { type: 'email', placeholder: 'name@example.edu.cn' })) +
        field('专家状态', selectHtml('ex-status', 'status', [{ value: '可用', label: '可用（可接受指派）' }, { value: '回避中', label: '回避中' }, { value: '停用', label: '停用' }], e.status || '可用'), { hint: '回避中或停用的专家不会被指派；同单位或担任指导教师时系统自动回避' }) +
        '</div></form>';
      showModal({
        title: rec ? '编辑专家 · ' + rec.code : '新增评审专家',
        width: 'md',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="ex-save">' + (rec ? '保存修改' : '保存专家') + '</button>',
        onMount: function (modal, close) {
          var btn = modal.querySelector('#ex-save');
          btn.onclick = async function () {
            var v = formValues(modal.querySelector('#ex-form'));
            if (!v.name) { toast('请输入专家姓名', 'error'); return; }
            setBtnLoading(btn, true, '保存中…');
            try {
              if (rec) await api.put('/api/experts/' + rec.id, v);
              else await api.post('/api/experts', v);
              toast(rec ? '专家信息已更新' : '评审专家入库成功', 'success');
              close(); load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var pd = await api.get('/api/experts?' + qs(st));
        var wl = await api.get('/api/experts/workload').catch(function () { return []; });
        var rows = (pd.records || []).map(function (e) {
          return '<tr>' +
            '<td class="nowrap"><b class="mono">' + esc(e.code) + '</b></td>' +
            '<td><div class="cell-main">' + esc(e.name) + '</div><div class="cell-sub">' + esc(e.title || '—') + '</div></td>' +
            '<td class="small">' + esc(e.unit || '—') + '</td>' +
            '<td class="small" style="max-width:220px"><div class="clamp2" title="' + esc(e.field || '') + '">' + esc(e.field || '—') + '</div></td>' +
            '<td class="text-center">' + esc(e.sessions || 0) + '</td>' +
            '<td class="small">' + esc(e.phone || '—') + '<br><span class="muted">' + esc(e.email || '') + '</span></td>' +
            '<td class="text-center">' + esc(e.assignCount || 0) + '</td>' +
            '<td>' + badge(e.status) + '</td>' +
            '<td><div class="act">' +
              '<button type="button" class="btn btn-xs" data-act="edit" data-id="' + e.id + '">编辑</button>' +
              '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + e.id + '">删除</button>' +
            '</div></td></tr>';
        }).join('');
        var wlRows = (wl || []).map(function (w) {
          return '<tr><td><div class="cell-main">' + esc(w.name) + '</div><div class="cell-sub">' + esc(w.code || '') + ' · ' + esc(w.unit || '—') + '</div></td>' +
            '<td class="small">' + esc(w.title || '—') + '</td>' +
            '<td>' + badge(w.status) + '</td>' +
            '<td class="text-center"><b>' + esc(w.assignCount || 0) + '</b></td>' +
            '<td class="text-center">' + esc(w.submittedCount || 0) + '</td>' +
            '<td class="text-center">' + esc(w.pendingCount || 0) + '</td>' +
            '<td class="text-center">' + esc(w.returnedCount || 0) + '</td></tr>';
        }).join('');
        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">评审专家</div>' +
          '<div class="page-desc">维护专家档案、回避状态与工作量分布；同单位、本人指导项目与回避/停用专家自动回避</div></div>' +
          '<div class="page-actions"><button type="button" class="btn btn-primary" id="ex-add">' + icon('plus', 15) + '新增专家</button></div></div>' +
          '<div class="card"><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="ex-kw" placeholder="姓名 / 编号 / 单位" value="' + esc(st.keyword) + '"></div>' +
            '<input class="input" id="ex-field-q" placeholder="按专业领域筛选" value="' + esc(st.field) + '" style="width:160px">' +
            '<select class="select" id="ex-status-q"><option value="">全部状态</option>' +
              ['可用', '回避中', '停用'].map(function (s) { return '<option value="' + s + '"' + (st.status === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="ex-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="ex-reset">重置</button>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>编号</th><th>姓名 / 职称</th><th>所在单位</th><th>专业领域</th><th class="text-center">届次</th><th>联系方式</th><th class="text-center">已指派</th><th>状态</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="9">' + emptyHtml('暂无评审专家，点击右上角“新增专家”入库') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(pd, '位专家') + '</div>' +
          '<div class="card"><div class="card-hd"><h3>专家工作量分布</h3><span class="muted small">已指派 / 已提交 / 在评 / 已退回</span></div>' +
          '<div class="table-wrap"><table class="table"><thead><tr><th>专家</th><th>职称</th><th>状态</th><th class="text-center">已指派</th><th class="text-center">已提交评分</th><th class="text-center">在评</th><th class="text-center">已退回</th></tr></thead><tbody>' +
          (wlRows || '<tr><td colspan="7">' + emptyHtml('暂无工作量数据') + '</td></tr>') + '</tbody></table></div></div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        main.onclick = async function (e) {
          if (e.target.closest('#ex-add')) { openForm(null); return; }
          if (e.target.closest('#ex-search')) {
            st.keyword = document.getElementById('ex-kw').value.trim();
            st.field = document.getElementById('ex-field-q').value.trim();
            st.status = document.getElementById('ex-status-q').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#ex-reset')) { st = { current: 1, size: 8, keyword: '', status: '', field: '' }; load(); return; }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var row = (pd.records || []).filter(function (x) { return String(x.id) === act.getAttribute('data-id'); })[0];
          if (act.getAttribute('data-act') === 'edit') { openForm(row); return; }
          if (act.getAttribute('data-act') === 'del') {
            var ok = await confirmDialog('确定删除专家「' + (row ? row.name : '') + '」吗？若已有指派记录将无法删除。', { title: '删除专家', okText: '删除', danger: true });
            if (!ok) return;
            try { await api.del('/api/experts/' + act.getAttribute('data-id')); toast('专家已删除', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '专家列表加载失败', 'ex-retry');
        var rb = document.getElementById('ex-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 专家指派 ---------------- */
PAGES.assignments = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问专家指派'); return; }
    var comps = [];
    try { comps = await fetchAllCompetitions(); } catch (e) { /* ignore */ }
    var st = { current: 1, size: 8, keyword: '', competitionId: '', status: '' };

    async function openAssign() {
      var regs = [], experts = [];
      try {
        var r1 = await api.get('/api/registrations?' + qs({ status: '审查通过', current: 1, size: 100 }));
        regs = r1.records || [];
        var r2 = await api.get('/api/experts?' + qs({ current: 1, size: 100 }));
        experts = r2.records || [];
      } catch (e) { toast(e.message || '加载可指派数据失败', 'error'); return; }
      if (!regs.length) { toast('暂无“审查通过”且等待指派的参赛项目，请先完成形式审查', 'warn'); return; }
      var regOpts = regs.map(function (r) {
        return { value: String(r.id), label: r.code + ' · ' + r.projectName + '（' + (r.competitionName || '') + ' · ' + r.status + '）' };
      });
      var expertHtml = experts.length ? experts.map(function (ex) {
        var disabled = ex.status !== '可用';
        return '<label><input type="checkbox" class="ap-expert" value="' + ex.id + '"' + (disabled ? ' disabled' : '') + '>' +
          '<span><b>' + esc(ex.name) + '</b> <span class="muted small">' + esc(ex.unit || '') + ' · ' + esc(ex.title || '') + ' · 已指派 ' + esc(ex.assignCount || 0) + '</span> ' +
          (disabled ? badge(ex.status) : '') + '</span>' +
          '<button type="button" class="btn btn-xs btn-ghost" data-avoid="' + ex.id + '" data-name="' + esc(ex.name) + '" title="校验该专家对所选项目是否回避">回避校验</button></label>';
      }).join('') : '<div class="empty">暂无可用专家</div>';
      var html = '<form id="ap-form" autocomplete="off">' +
        field('参赛项目（仅形式审查通过）', selectHtml('ap-reg', 'registrationId', regOpts, '', { placeholder: '请选择参赛项目', required: true }), { req: true }) +
        '<div class="form-grid mt12">' +
          field('指派人数', inputHtml('ap-count', 'count', 3, { type: 'number', min: 1, max: 5, required: true }), { req: true, hint: '默认 3 位，最多 5 位；不勾选专家时按工作量最少自动均衡指派' }) +
          field('指派模式', '<div class="step-hint" style="margin-top:0">' + icon('info', 14) + '<span>勾选专家=手动指定（人数须与指派人数一致）；不勾选=系统自动推荐并自动回避</span></div>') +
        '</div>' +
        '<div class="section-title mt12">手动指定专家（可选）</div>' +
        '<div class="expert-pick" id="ap-experts">' + expertHtml + '</div>' +
        '</form>';
      showModal({
        title: '指派评审专家',
        width: 'lg',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="ap-save">确认指派</button>',
        onMount: function (modal, close) {
          modal.addEventListener('click', async function (e) {
            var b = e.target.closest('[data-avoid]');
            if (!b) return;
            var regId = modal.querySelector('#ap-reg').value;
            if (!regId) { toast('请先选择参赛项目，再校验回避关系', 'warn'); return; }
            try {
              var res = await api.get('/api/experts/' + b.getAttribute('data-avoid') + '/avoid?registrationId=' + regId);
              toast(b.getAttribute('data-name') + '：' + (res.reason || (res.avoid ? '需回避' : '无需回避')), res.avoid ? 'warn' : 'success');
            } catch (err) { toast(err.message, 'error'); }
          });
          var btn = modal.querySelector('#ap-save');
          btn.onclick = async function () {
            var v = formValues(modal.querySelector('#ap-form'));
            var ids = [];
            modal.querySelectorAll('.ap-expert:checked').forEach(function (c) { ids.push(Number(c.value)); });
            if (!v.registrationId) { toast('请选择参赛项目', 'error'); return; }
            var count = Number(v.count) || 0;
            if (count < 1 || count > 5) { toast('指派人数须在 1—5 之间', 'error'); return; }
            if (ids.length > 0 && ids.length !== count) { toast('已勾选 ' + ids.length + ' 位专家，与指派人数（' + count + '）不一致', 'error'); return; }
            var body = { registrationId: Number(v.registrationId), count: count };
            if (ids.length) body.expertIds = ids;
            setBtnLoading(btn, true, '指派中…');
            try {
              var list = await api.post('/api/assignments', body);
              toast('指派成功：' + (list || []).map(function (a) { return a.expertName; }).join('、') + '（已自动校验回避）', 'success');
              close(); load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var pd = await api.get('/api/assignments?' + qs(st));
        var rows = (pd.records || []).map(function (a) {
          return '<tr>' +
            '<td><div class="cell-main mono">' + esc(a.code) + '</div><div class="cell-sub">' + fmt(a.assignTime) + '</div></td>' +
            '<td><div class="cell-main">' + esc(a.projectName || '—') + '</div><div class="cell-sub">' + esc(a.registrationCode || '') + ' · ' + esc(a.track || '') + ' / ' + esc(a.groupName || '') + '</div></td>' +
            '<td class="small">' + esc(a.competitionName || '—') + '</td>' +
            '<td><div class="cell-main">' + esc(a.expertName || '—') + '</div><div class="cell-sub">' + esc(a.expertUnit || '') + ' · ' + esc(a.expertTitle || '') + '</div></td>' +
            '<td class="text-center"><b>' + esc(a.matchScore || '—') + '</b></td>' +
            '<td>' + badge(a.status) + '</td>' +
            '<td class="small nowrap">' + (a.acceptTime ? '接受 ' + fmt(a.acceptTime) + '<br>' : '') + (a.submitTime ? '提交 ' + fmt(a.submitTime) : '') + '</td>' +
            '<td><div class="act">' +
              (a.status === '已指派' ? '<button type="button" class="btn btn-xs btn-soft" data-act="accept" data-id="' + a.id + '">接受</button>' : '') +
              ((a.status === '已指派' || a.status === '已接受') ? '<button type="button" class="btn btn-xs" data-act="return" data-id="' + a.id + '">退回</button>' : '') +
              (a.status !== '已提交' ? '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + a.id + '">撤回</button>' : '') +
              ((a.status === '已接受' || a.status === '已指派') ? '<a class="btn btn-xs btn-soft" href="#/scores">去评分</a>' : '') +
            '</div></td></tr>';
        }).join('');
        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">专家指派</div>' +
          '<div class="page-desc">仅“审查通过”项目且竞赛处于“评审中”时可指派；同一项目同时在评专家不可重复指派，最多 5 位</div></div>' +
          '<div class="page-actions"><button type="button" class="btn btn-primary" id="ap-add">' + icon('plus', 15) + '指派专家</button></div></div>' +
          '<div class="card"><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="ap-kw" placeholder="项目名称 / 专家姓名 / 编号" value="' + esc(st.keyword) + '"></div>' +
            compSelectHtml('ap-comp', comps, st.competitionId) +
            '<select class="select" id="ap-status-q"><option value="">全部状态</option>' +
              ['已指派', '已接受', '已提交', '已退回'].map(function (s) { return '<option value="' + s + '"' + (st.status === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="ap-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="ap-reset">重置</button>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>指派编号 / 时间</th><th>参赛项目</th><th>所属竞赛</th><th>评审专家</th><th class="text-center">匹配度</th><th>状态</th><th>接受 / 提交时间</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="8">' + emptyHtml('暂无指派记录，点击右上角“指派专家”开始') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(pd, '条指派') + '</div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        main.onclick = async function (e) {
          if (e.target.closest('#ap-add')) { openAssign(); return; }
          if (e.target.closest('#ap-search')) {
            st.keyword = document.getElementById('ap-kw').value.trim();
            st.competitionId = document.getElementById('ap-comp').value;
            st.status = document.getElementById('ap-status-q').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#ap-reset')) { st = { current: 1, size: 8, keyword: '', competitionId: '', status: '' }; load(); return; }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var id = act.getAttribute('data-id');
          var t = act.getAttribute('data-act');
          if (t === 'accept') {
            try { await api.put('/api/assignments/' + id + '/accept'); toast('专家已接受指派', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
            return;
          }
          if (t === 'del') {
            var ok = await confirmDialog('确定撤回该条专家指派吗？专家工作量将同步扣减。', { title: '撤回指派', okText: '撤回', danger: true });
            if (!ok) return;
            try { await api.del('/api/assignments/' + id); toast('指派已撤回', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
            return;
          }
          if (t === 'return') {
            showModal({
              title: '退回指派',
              width: 'sm',
              html: '<form id="rt-form">' + field('退回原因', textareaHtml('rt-reason', 'reason', '', { rows: 3, placeholder: '请填写退回原因（必填）' }), { req: true }) + '</form>',
              footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="rt-save">确认退回</button>',
              onMount: function (modal, close) {
                var btn = modal.querySelector('#rt-save');
                btn.onclick = async function () {
                  var reason = modal.querySelector('#rt-reason').value.trim();
                  if (!reason) { toast('请填写退回原因', 'error'); return; }
                  setBtnLoading(btn, true, '提交中…');
                  try {
                    await api.put('/api/assignments/' + id + '/return', { reason: reason });
                    toast('已退回该指派', 'success'); close(); load();
                  } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
                };
              }
            });
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '指派列表加载失败', 'ap-retry');
        var rb = document.getElementById('ap-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 评审打分 ---------------- */
PAGES.scores = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问评审打分'); return; }
    var comps = [];
    try { comps = await fetchAllCompetitions(); } catch (e) { /* ignore */ }
    var weights = (dict().weights) || { innovation: 0.25, commercial: 0.20, team: 0.15, social: 0.20, presentation: 0.20 };
    var st = { current: 1, size: 8, keyword: '', competitionId: '', status: '' };

    async function openScoreModal() {
      var assigns = [];
      try {
        var r = await api.get('/api/assignments?' + qs({ current: 1, size: 100 }));
        assigns = (r.records || []).filter(function (a) { return a.status !== '已退回'; });
      } catch (e) { toast(e.message || '加载指派单失败', 'error'); return; }
      if (!assigns.length) { toast('暂无可评分的指派记录，请先指派专家并由专家接受', 'warn'); return; }
      var opts = assigns.map(function (a) {
        return { value: String(a.id), label: a.code + ' · ' + a.projectName + ' · ' + a.expertName + '（' + a.status + '）' };
      });
      function pct(w) { return Math.round((Number(w) || 0) * 100); }
      var html = '<form id="sc-form" autocomplete="off">' +
        field('选择指派单', selectHtml('sc-assign', 'assignId', opts, '', { placeholder: '请选择待评分的指派单', required: true }), { req: true, hint: '已提交过的指派单可在此修正评分；已退回的指派单不可评分' }) +
        '<div class="section-title mt12">五维要素评分（百分制，按权重合成加权总分）</div>' +
        '<div class="score-form-grid">' +
          '<div class="score-item"><label>项目创新性 <em>权重 ' + pct(weights.innovation) + '%</em></label><input class="input sc-dim" id="sc-innovation" type="number" min="0" max="100" step="0.1" placeholder="0 - 100"></div>' +
          '<div class="score-item"><label>商业价值与可行性 <em>权重 ' + pct(weights.commercial) + '%</em></label><input class="input sc-dim" id="sc-commercial" type="number" min="0" max="100" step="0.1" placeholder="0 - 100"></div>' +
          '<div class="score-item"><label>团队协作与执行力 <em>权重 ' + pct(weights.team) + '%</em></label><input class="input sc-dim" id="sc-team" type="number" min="0" max="100" step="0.1" placeholder="0 - 100"></div>' +
          '<div class="score-item"><label>社会价值与带动就业 <em>权重 ' + pct(weights.social) + '%</em></label><input class="input sc-dim" id="sc-social" type="number" min="0" max="100" step="0.1" placeholder="0 - 100"></div>' +
          '<div class="score-item"><label>现场表达与答辩 <em>权重 ' + pct(weights.presentation) + '%</em></label><input class="input sc-dim" id="sc-presentation" type="number" min="0" max="100" step="0.1" placeholder="0 - 100"></div>' +
          '<div class="score-item"><label>评分评语 <em>选填，最多 500 字</em></label>' + textareaHtml('sc-comment', 'comment', '', { rows: 2, maxlength: 500, placeholder: '简要说明评分理由与改进建议' }) + '</div>' +
          '<div class="total-box"><span>' + icon('star', 18) + ' 加权总分</span><b id="sc-total">—</b></div>' +
        '</div></form>';
      showModal({
        title: '提交评审评分',
        width: 'lg',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="sc-save">提交评分</button>',
        onMount: function (modal, close) {
          function dimVal(name) { return Number(modal.querySelector('#sc-' + name).value); }
          function updateTotal() {
            var vals = ['innovation', 'commercial', 'team', 'social', 'presentation'].map(function (n) {
              var el = modal.querySelector('#sc-' + n);
              return el.value === '' ? NaN : Number(el.value);
            });
            if (vals.some(function (x) { return isNaN(x); })) { modal.querySelector('#sc-total').textContent = '—'; return; }
            var total = vals[0] * weights.innovation + vals[1] * weights.commercial + vals[2] * weights.team + vals[3] * weights.social + vals[4] * weights.presentation;
            modal.querySelector('#sc-total').textContent = (Math.round(total * 100) / 100).toFixed(2) + ' 分';
          }
          modal.querySelector('#sc-form').addEventListener('input', updateTotal);
          var assignSel = modal.querySelector('#sc-assign');
          assignSel.onchange = async function () {
            ['innovation', 'commercial', 'team', 'social', 'presentation'].forEach(function (n) { modal.querySelector('#sc-' + n).value = ''; });
            modal.querySelector('#sc-comment').value = '';
            updateTotal();
            if (!assignSel.value) return;
            try {
              var sc = await api.get('/api/scores/by-assign/' + assignSel.value);
              if (sc) {
                ['innovation', 'commercial', 'team', 'social', 'presentation'].forEach(function (n) { modal.querySelector('#sc-' + n).value = sc[n]; });
                modal.querySelector('#sc-comment').value = sc.comment || '';
                updateTotal();
                toast('该指派已评分，已载入原评分（提交将覆盖修正）', 'info');
              }
            } catch (e2) { /* 尚未评分，忽略 */ }
          };
          var btn = modal.querySelector('#sc-save');
          btn.onclick = async function () {
            var assignId = assignSel.value;
            if (!assignId) { toast('请选择指派单', 'error'); return; }
            var body = { assignId: Number(assignId), comment: modal.querySelector('#sc-comment').value.trim() };
            var names = ['innovation', 'commercial', 'team', 'social', 'presentation'];
            for (var i = 0; i < names.length; i++) {
              var raw = modal.querySelector('#sc-' + names[i]).value;
              if (raw === '') { toast('请完整填写五项要素评分', 'error'); return; }
              var num = Number(raw);
              if (isNaN(num) || num < 0 || num > 100) { toast('评分须在 0—100 分之间', 'error'); return; }
              body[names[i]] = num;
            }
            setBtnLoading(btn, true, '提交中…');
            try {
              var saved = await api.post('/api/scores', body);
              toast('评分提交成功，加权总分 ' + saved.total + ' 分', 'success');
              close(); load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var pd = await api.get('/api/scores?' + qs(st));
        var rows = (pd.records || []).map(function (s) {
          return '<tr>' +
            '<td><div class="cell-main mono">' + esc(s.code) + '</div><div class="cell-sub">' + fmt(s.scoreTime) + '</div></td>' +
            '<td><div class="cell-main">' + esc(s.projectName || '—') + '</div><div class="cell-sub">' + esc(s.registrationCode || '') + '</div></td>' +
            '<td class="small">' + esc(s.competitionName || '—') + '</td>' +
            '<td><div class="cell-main">' + esc(s.expertName || '—') + '</div><div class="cell-sub">' + esc(s.expertUnit || '') + '</div></td>' +
            '<td class="small mono nowrap">' + esc(s.innovation) + ' / ' + esc(s.commercial) + ' / ' + esc(s.team) + ' / ' + esc(s.social) + ' / ' + esc(s.presentation) + '</td>' +
            '<td><b>' + esc(s.total) + '</b></td>' +
            '<td class="small" style="max-width:180px"><div class="clamp2" title="' + esc(s.comment || '') + '">' + esc(s.comment || '—') + '</div></td>' +
            '<td>' + badge(s.status) + '</td>' +
            '<td><button type="button" class="btn btn-xs" data-act="detail" data-id="' + s.id + '">查看</button></td></tr>';
        }).join('');
        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">评审打分</div>' +
          '<div class="page-desc">五维加权：创新性 25% + 商业价值 20% + 团队协作 15% + 社会价值 20% + 现场表达 20%，百分制保留两位小数</div></div>' +
          '<div class="page-actions"><button type="button" class="btn btn-primary" id="sc-add">' + icon('plus', 15) + '提交评分</button></div></div>' +
          '<div class="card"><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="sc-kw" placeholder="项目名称 / 专家 / 评分编号" value="' + esc(st.keyword) + '"></div>' +
            compSelectHtml('sc-comp', comps, st.competitionId) +
            '<select class="select" id="sc-status-q"><option value="">全部状态</option>' +
              ['已提交', '草稿'].map(function (s) { return '<option value="' + s + '"' + (st.status === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="sc-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="sc-reset">重置</button>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>评分编号 / 时间</th><th>参赛项目</th><th>所属竞赛</th><th>评审专家</th><th>五维要素分（创/商/团/社/表）</th><th>加权总分</th><th>评语</th><th>状态</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="9">' + emptyHtml('暂无评分记录，点击右上角“提交评分”开始') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(pd, '份评分') + '</div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        main.onclick = async function (e) {
          if (e.target.closest('#sc-add')) { openScoreModal(); return; }
          if (e.target.closest('#sc-search')) {
            st.keyword = document.getElementById('sc-kw').value.trim();
            st.competitionId = document.getElementById('sc-comp').value;
            st.status = document.getElementById('sc-status-q').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#sc-reset')) { st = { current: 1, size: 8, keyword: '', competitionId: '', status: '' }; load(); return; }
          var act = e.target.closest('[data-act="detail"]');
          if (act) {
            var id = act.getAttribute('data-id');
            var s = (pd.records || []).filter(function (x) { return String(x.id) === String(id); })[0];
            if (!s) return;
            showModal({
              title: '评分详情 · ' + s.code,
              width: 'md',
              html: '<div class="kv-grid">' +
                kvHtml('参赛项目', esc(s.projectName || '—')) + kvHtml('竞赛', esc(s.competitionName || '—')) +
                kvHtml('评审专家', esc(s.expertName || '—') + ' · ' + esc(s.expertUnit || '')) + kvHtml('状态 / 时间', badge(s.status) + ' ' + fmt(s.scoreTime)) +
                kvHtml('项目创新性（25%）', esc(s.innovation) + ' 分') + kvHtml('商业价值与可行性（20%）', esc(s.commercial) + ' 分') +
                kvHtml('团队协作与执行力（15%）', esc(s.team) + ' 分') + kvHtml('社会价值与带动就业（20%）', esc(s.social) + ' 分') +
                kvHtml('现场表达与答辩（20%）', esc(s.presentation) + ' 分') + kvHtml('加权总分', '<b>' + esc(s.total) + ' 分</b>') +
                kvHtml('评分评语', esc(s.comment || '—'), true) +
                '</div>',
              footer: '<button type="button" class="btn" data-modal-close>关闭</button>'
            });
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '评分列表加载失败', 'sc-retry');
        var rb = document.getElementById('sc-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 成绩合成与复核 ---------------- */
PAGES.results = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问成绩管理'); return; }
    var comps = [];
    try { comps = await fetchAllCompetitions(); } catch (e) { /* ignore */ }
    var defComp = comps.find(function (c) { return c.status === '已公示' || c.status === '已结束'; }) || comps[0];
    var st = { current: 1, size: 8, keyword: '', competitionId: defComp ? String(defComp.id) : '', awardLevel: '', consistency: '' };
    var apSt = { current: 1, size: 6, keyword: '', status: '' };

    async function openCalcResult(res) {
      var awards = res.awardCounts || {};
      var awardHtml = '';
      Object.keys(awards).forEach(function (k) { awardHtml += kvHtml(k, esc(awards[k]) + ' 项'); });
      showModal({
        title: '成绩合成与排名完成',
        width: 'md',
        html: '<div class="mini-stats">' +
          '<div class="mini-stat"><b>' + esc(res.total === undefined ? '—' : res.total) + '</b><span>参与项目数</span></div>' +
          '<div class="mini-stat"><b>' + esc(res.scored === undefined ? '—' : res.scored) + '</b><span>成功合成成绩</span></div>' +
          '<div class="mini-stat"><b>' + esc(res.skipped === undefined ? '—' : res.skipped) + '</b><span>评分不足跳过</span></div>' +
          '<div class="mini-stat"><b>' + esc(res.competitionStatus || '—') + '</b><span>竞赛当前状态</span></div>' +
          '</div><div class="kv-grid mt16">' +
          kvHtml('竞赛', esc(res.competitionName || '—')) + kvHtml('合成时间', fmt(res.calcTime)) +
          (res.skippedList && res.skippedList.length ? kvHtml('跳过原因', esc(res.skippedList.join('；')), true) : '') +
          (awardHtml || '') +
          '</div><div class="step-hint mt12">' + icon('info', 14) + '<span>规则：每位专家须已提交评分，≥3 位专家方可合成；≥5 位专家去掉一个最高分与一个最低分后取平均；组内专家总分差超过 20 分标记“需复核”；按赛道+组别分组排名，一/二/三等奖分别约占 10% / 20% / 30%。竞赛将自动流转为“已公示”。</span></div>',
        footer: '<button type="button" class="btn btn-primary" data-modal-close>知道了</button>'
      });
    }

    async function showResultDetail(regId, title) {
      try {
        var scores = await api.get('/api/scores/by-registration/' + regId).catch(function () { return []; });
        var appeals = await api.get('/api/appeals/by-registration/' + regId).catch(function () { return []; });
        var scHtml = scores.length ? '<table class="table"><thead><tr><th>专家</th><th>创新</th><th>商业</th><th>团队</th><th>社会</th><th>表达</th><th>总分</th><th>评语</th></tr></thead><tbody>' +
          scores.map(function (s) {
            return '<tr><td><b>' + esc(s.expertName || '—') + '</b><div class="cell-sub">' + esc(s.expertUnit || '') + '</div></td>' +
              '<td>' + esc(s.innovation) + '</td><td>' + esc(s.commercial) + '</td><td>' + esc(s.team) + '</td><td>' + esc(s.social) + '</td><td>' + esc(s.presentation) + '</td>' +
              '<td><b>' + esc(s.total) + '</b></td><td class="small">' + esc(s.comment || '—') + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('暂无评分记录');
        var apHtml = appeals.length ? '<table class="table"><thead><tr><th>申请编号</th><th>申请人</th><th>理由</th><th>状态</th><th>处理意见</th><th>申请时间</th></tr></thead><tbody>' +
          appeals.map(function (a) {
            return '<tr><td class="nowrap">' + esc(a.code) + '</td><td>' + esc(a.applicantName || '—') + '</td><td class="small">' + esc(a.reason || '') + '</td>' +
              '<td>' + badge(a.status) + '</td><td class="small">' + esc(a.reply || '—') + '</td><td class="nowrap">' + fmt(a.applyTime) + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('该项目暂无复核申请');
        showModal({
          title: title || '成绩明细',
          width: 'lg',
          html: '<div class="section-title">专家评分明细（' + scores.length + ' 份）</div><div class="table-wrap">' + scHtml + '</div>' +
            '<div class="section-title mt16">成绩复核记录（' + appeals.length + ' 条）</div><div class="table-wrap">' + apHtml + '</div>',
          footer: '<button type="button" class="btn" data-modal-close>关闭</button>'
        });
      } catch (err) { toast(err.message, 'error'); }
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var pd = await api.get('/api/results?' + qs(st));
        var apd = await api.get('/api/appeals?' + qs(apSt));
        var compForCalc = st.competitionId || '';

        var resultRows = (pd.records || []).map(function (r) {
          return '<tr>' +
            '<td><div class="cell-main">' + esc(r.projectName || '—') + '</div><div class="cell-sub">' + esc(r.registrationCode || '') + ' · ' + esc(r.college || '') + '</div></td>' +
            '<td class="small">' + esc(r.competitionName || '—') + '<br><span class="muted">' + esc(r.track || '') + ' · ' + esc(r.groupName || '') + '</span></td>' +
            '<td class="text-center">' + esc(r.expertCount) + '</td>' +
            '<td class="small nowrap">' + esc(r.minScore) + ' / ' + esc(r.maxScore) + '</td>' +
            '<td><span class="' + (Number(r.diff) > 20 ? 'badge red' : '') + '">' + esc(r.diff) + '</span></td>' +
            '<td class="text-center">' + (Number(r.removeExtreme) === 1 ? badge('去极值') : '<span class="muted">否</span>') + '</td>' +
            '<td><b style="font-size:15px">' + esc(r.finalScore) + '</b></td>' +
            '<td class="text-center">第 ' + esc(r.rankNo) + ' / ' + esc(r.groupTotal) + ' 名</td>' +
            '<td>' + badge(r.awardLevel) + '</td>' +
            '<td>' + badge(r.consistency) + '</td>' +
            '<td><div class="act"><button type="button" class="btn btn-xs" data-act="detail" data-reg="' + r.registrationId + '" data-title="成绩明细 · ' + esc(r.projectName || '') + '">评分明细</button></div></td></tr>';
        }).join('');

        var appealRows = (apd.records || []).map(function (a) {
          return '<tr>' +
            '<td><div class="cell-main mono">' + esc(a.code) + '</div><div class="cell-sub">' + fmt(a.applyTime) + '</div></td>' +
            '<td><div class="cell-main">' + esc(a.projectName || '—') + '</div><div class="cell-sub">' + esc(a.registrationCode || '') + ' · ' + esc(a.competitionName || '') + '</div></td>' +
            '<td class="small">' + esc(a.applicantName || '—') + '</td>' +
            '<td class="small" style="max-width:220px"><div class="clamp2" title="' + esc(a.reason || '') + '">' + esc(a.reason || '') + '</div></td>' +
            '<td>' + badge(a.status) + '</td>' +
            '<td class="small" style="max-width:160px"><div class="clamp2" title="' + esc(a.reply || '') + '">' + esc(a.reply || '—') + '</div></td>' +
            '<td><div class="act">' +
              (a.status === '待处理'
                ? '<button type="button" class="btn btn-xs btn-soft" data-act="appeal" data-id="' + a.id + '" data-status="已受理">受理</button>' +
                  '<button type="button" class="btn btn-xs" data-act="appeal" data-id="' + a.id + '" data-status="已驳回">驳回</button>'
                : '<span class="muted small">已处理</span>') +
            '</div></td></tr>';
        }).join('');

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">成绩与复核</div>' +
          '<div class="page-desc">按赛道与组别分组排名、按比例评定获奖等级，支持成绩合成、一致性校验、CSV 导出与复核处理</div></div></div>' +
          '<div class="card"><div class="toolbar">' +
            compSelectHtml('rs-comp', comps, st.competitionId, { placeholder: '全部竞赛（合成需选择竞赛）' }) +
            '<button type="button" class="btn btn-primary btn-sm" id="rs-calc">' + icon('star', 14) + '合成成绩与排名</button>' +
            '<button type="button" class="btn btn-soft btn-sm" id="rs-consistency">' + icon('alert', 14) + '一致性校验</button>' +
            '<button type="button" class="btn btn-sm" id="rs-export">' + icon('download', 14) + '导出成绩单 CSV</button>' +
            '<div class="grow"></div>' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="rs-kw" placeholder="项目名称 / 编号" value="' + esc(st.keyword) + '"></div>' +
            '<select class="select" id="rs-award"><option value="">全部获奖等级</option>' +
              (dict().awardLevels || []).map(function (s) { return '<option value="' + esc(s) + '"' + (st.awardLevel === s ? ' selected' : '') + '>' + esc(s) + '</option>'; }).join('') + '</select>' +
            '<select class="select" id="rs-cons"><option value="">全部一致性</option>' +
              ['一致', '需复核'].map(function (s) { return '<option value="' + s + '"' + (st.consistency === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>' +
            '<button type="button" class="btn btn-sm" id="rs-search">查询</button>' +
            '<button type="button" class="btn btn-sm" id="rs-reset">重置</button>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>参赛项目</th><th>竞赛 / 赛道 / 组别</th><th class="text-center">专家数</th><th>最低 / 最高分</th><th>最大分差</th><th class="text-center">去极值</th><th>最终得分</th><th>组内名次</th><th>获奖等级</th><th>一致性</th><th>操作</th>' +
          '</tr></thead><tbody>' + (resultRows || '<tr><td colspan="11">' + emptyHtml('暂无成绩记录，选择竞赛后点击“合成成绩与排名”') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(pd, '条成绩') + '</div>' +
          '<div class="card"><div class="card-hd"><h3>成绩复核申请</h3>' +
            '<div class="flex gap8 wrap">' +
              '<select class="select" id="ap-status-q" style="height:32px"><option value="">全部状态</option>' +
                ['待处理', '已受理', '已驳回'].map(function (s) { return '<option value="' + s + '"' + (apSt.status === s ? ' selected' : '') + '>' + s + '</option>'; }).join('') + '</select>' +
              '<input class="input" id="ap-kw" placeholder="项目 / 申请人" value="' + esc(apSt.keyword) + '" style="height:32px;width:150px">' +
              '<button type="button" class="btn btn-sm" id="ap-search">查询</button>' +
            '</div></div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>申请编号 / 时间</th><th>项目 / 竞赛</th><th>申请人</th><th>复核理由</th><th>状态</th><th>处理意见</th><th>操作</th>' +
          '</tr></thead><tbody>' + (appealRows || '<tr><td colspan="7">' + emptyHtml('暂无成绩复核申请') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(apd, '条复核') + '</div>';
        bindPager(main, pd, function (p) { st.current = p; load(); });
        bindPager(main, apd, function (p) { apSt.current = p; load(); });

        main.onclick = async function (e) {
          if (e.target.closest('#rs-calc')) {
            var cid = document.getElementById('rs-comp').value;
            if (!cid) { toast('请先选择要合成成绩的竞赛', 'warn'); return; }
            var ok = await confirmDialog('将对该竞赛“审查通过”的项目按专家评分合成最终成绩，按赛道+组别分组排名并评定获奖等级，竞赛状态将自动转为“已公示”，是否继续？', { title: '合成成绩', okText: '开始合成' });
            if (!ok) return;
            var btn = e.target.closest('#rs-calc');
            setBtnLoading(btn, true, '合成中…');
            try {
              var res = await api.post('/api/results/calc?competitionId=' + cid);
              st.competitionId = cid;
              openCalcResult(res || {});
              load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
            return;
          }
          if (e.target.closest('#rs-consistency')) {
            var cid2 = document.getElementById('rs-comp').value;
            if (!cid2) { toast('请先选择要校验的竞赛', 'warn'); return; }
            try {
              var list = await api.get('/api/results/consistency?competitionId=' + cid2);
              list = list || [];
              var html = list.length ? '<div class="table-wrap"><table class="table"><thead><tr><th>项目</th><th>专家数</th><th>最低 / 最高</th><th>最大分差</th><th>最终得分</th><th>一致性</th></tr></thead><tbody>' +
                list.map(function (r) {
                  return '<tr><td><b>' + esc(r.projectName || '—') + '</b><div class="cell-sub">' + esc(r.registrationCode || '') + '</div></td><td>' + esc(r.expertCount) + '</td>' +
                    '<td>' + esc(r.minScore) + ' / ' + esc(r.maxScore) + '</td><td><span class="badge red">' + esc(r.diff) + '</span></td><td><b>' + esc(r.finalScore) + '</b></td><td>' + badge(r.consistency) + '</td></tr>';
                }).join('') + '</tbody></table></div>' : emptyHtml('未发现分差超过 20 分的项目，成绩一致性良好');
              showModal({ title: '成绩一致性校验结果', width: 'lg', html: html, footer: '<button type="button" class="btn btn-primary" data-modal-close>知道了</button>' });
            } catch (err) { toast(err.message, 'error'); }
            return;
          }
          if (e.target.closest('#rs-export')) {
            var cid3 = document.getElementById('rs-comp').value;
            if (!cid3) { toast('请先选择要导出成绩单的竞赛', 'warn'); return; }
            downloadFile('/api/results/export?competitionId=' + cid3, '竞赛成绩单.csv');
            return;
          }
          if (e.target.closest('#rs-search')) {
            st.competitionId = document.getElementById('rs-comp').value;
            st.keyword = document.getElementById('rs-kw').value.trim();
            st.awardLevel = document.getElementById('rs-award').value;
            st.consistency = document.getElementById('rs-cons').value;
            st.current = 1; load(); return;
          }
          if (e.target.closest('#rs-reset')) {
            st.current = 1; st.keyword = ''; st.awardLevel = ''; st.consistency = ''; load(); return;
          }
          if (e.target.closest('#ap-search')) {
            apSt.keyword = document.getElementById('ap-kw').value.trim();
            apSt.status = document.getElementById('ap-status-q').value;
            apSt.current = 1; load(); return;
          }
          var det = e.target.closest('[data-act="detail"]');
          if (det) { showResultDetail(det.getAttribute('data-reg'), det.getAttribute('data-title')); return; }
          var apBtn = e.target.closest('[data-act="appeal"]');
          if (apBtn) {
            var apId = apBtn.getAttribute('data-id');
            showModal({
              title: '处理成绩复核申请',
              width: 'sm',
              html: '<form id="aph-form">' +
                field('处理结果', selectHtml('aph-status', 'status', ['已受理', '已驳回'], '已受理', { required: true }), { req: true }) +
                field('处理意见', textareaHtml('aph-reply', 'reply', '', { rows: 3, maxlength: 500, placeholder: '请填写复核说明或处理意见（必填）' }), { full: true, req: true }) +
                '</form>',
              footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="aph-save">提交处理</button>',
              onMount: function (modal, close) {
                var btn = modal.querySelector('#aph-save');
                btn.onclick = async function () {
                  var v = formValues(modal.querySelector('#aph-form'));
                  if (!v.reply) { toast('请填写处理意见', 'error'); return; }
                  setBtnLoading(btn, true, '提交中…');
                  try {
                    await api.put('/api/appeals/' + apId + '/handle', { status: v.status, reply: v.reply });
                    toast('复核申请已' + v.status, 'success');
                    close(); load();
                  } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
                };
              }
            });
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '成绩数据加载失败', 'rs-retry');
        var rb = document.getElementById('rs-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 成果库与转化跟踪 ---------------- */
PAGES.achievements = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问成果库'); return; }
    var dd = dict();
    var st = { tab: 'achievements', ach: { current: 1, size: 6, keyword: '', type: '', status: '', convertible: '' }, tf: { current: 1, size: 6, keyword: '', stage: '' } };

    async function openAchForm(rec) {
      var regs = [];
      try {
        var r = await api.get('/api/registrations?' + qs({ current: 1, size: 100 }));
        regs = (r.records || []).filter(function (x) { return x.hasResult === true || String(x.id) === String(rec && rec.registrationId); });
      } catch (e) { /* ignore */ }
      if (!regs.length && !rec) { toast('暂无已合成成绩的参赛项目，请先完成成绩合成', 'warn'); return; }
      var a = rec || { name: '', type: (dd.achievementTypes || ['专利'])[0], obtainDate: todayStr(), signUnit: App.user.college || '创新创业学院', convertible: 1, remark: '', registrationId: '' };
      var regOpts = regs.map(function (r2) {
        return { value: String(r2.id), label: r2.code + ' · ' + r2.projectName + '（' + (r2.status || '') + '）' };
      });
      var html = '<form id="ach-form" autocomplete="off"><div class="form-grid">' +
        field('关联参赛项目', selectHtml('ach-reg', 'registrationId', regOpts, a.registrationId ? String(a.registrationId) : '', { placeholder: '请选择已有评审成绩的项目', required: true }), { full: true, req: true, hint: rec ? '已登记成果的项目不可更换关联报名' : '仅可选择已合成评审成绩的项目' }) +
        field('成果名称', inputHtml('ach-name', 'name', a.name, { placeholder: '如 智能评审系统软件著作权', required: true }), { req: true }) +
        field('成果类型', selectHtml('ach-type', 'type', dd.achievementTypes || [], a.type, { required: true }), { req: true }) +
        field('取得日期', '<input class="input" type="date" id="ach-date" name="obtainDate" value="' + esc(a.obtainDate || todayStr()) + '" required>', { req: true }) +
        field('署名单位', inputHtml('ach-unit', 'signUnit', a.signUnit, { placeholder: '如 创新创业学院' })) +
        field('是否可转化', '<label class="checkbox-line"><input type="checkbox" id="ach-conv" name="convertible" ' + (a.convertible === 0 ? '' : 'checked') + '> 可对接转化（可建立转化跟踪单）</label>', { full: true }) +
        field('备注', textareaHtml('ach-remark', 'remark', a.remark || '', { rows: 2, maxlength: 500, placeholder: '成果说明、证书编号等（选填）' }), { full: true }) +
        '</div></form>';
      showModal({
        title: rec ? '编辑成果 · ' + rec.code : '登记项目成果',
        width: 'md',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="ach-save">' + (rec ? '保存修改' : '登记成果') + '</button>',
        onMount: function (modal, close) {
          if (rec) modal.querySelector('#ach-reg').disabled = true;
          var btn = modal.querySelector('#ach-save');
          btn.onclick = async function () {
            var v = formValues(modal.querySelector('#ach-form'));
            if (!v.registrationId) { toast('请选择关联参赛项目', 'error'); return; }
            if (!v.name) { toast('请输入成果名称', 'error'); return; }
            if (!v.obtainDate) { toast('请选择取得日期', 'error'); return; }
            v.convertible = modal.querySelector('#ach-conv').checked ? 1 : 0;
            setBtnLoading(btn, true, '保存中…');
            try {
              if (rec) await api.put('/api/achievements/' + rec.id, v);
              else await api.post('/api/achievements', v);
              toast(rec ? '成果信息已更新' : '成果登记成功', 'success');
              close(); load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function openTfForm(rec, presetAchId) {
      var achs = [];
      try {
        var r = await api.get('/api/achievements?' + qs({ current: 1, size: 100 }));
        achs = (r.records || []).filter(function (a) {
          if (String(a.id) === String(rec && rec.achievementId)) return true;
          return Number(a.convertible) === 1 && a.status !== '已作废';
        });
      } catch (e) { /* ignore */ }
      if (!achs.length) { toast('暂无可转化的项目成果，请先登记可转化成果', 'warn'); return; }
      var t = rec || { achievementId: presetAchId || '', partner: '', mode: (dd.transformModes || ['技术许可'])[0], amount: '', follower: App.user.realName || '' };
      var achOpts = achs.map(function (a) {
        return { value: String(a.id), label: a.code + ' · ' + a.name + '（' + a.type + ' · ' + (a.projectName || '') + '）' };
      });
      var html = '<form id="tf-form" autocomplete="off"><div class="form-grid">' +
        field('关联可转化成果', selectHtml('tf-ach', 'achievementId', achOpts, t.achievementId ? String(t.achievementId) : '', { placeholder: '请选择可转化成果', required: true }), { full: true, req: true }) +
        field('对接单位', inputHtml('tf-partner', 'partner', t.partner, { placeholder: '如 某某科技有限公司', required: true }), { req: true }) +
        field('转化方式', selectHtml('tf-mode', 'mode', dd.transformModes || [], t.mode, { required: true }), { req: true }) +
        field('合同金额（万元）', inputHtml('tf-amount', 'amount', t.amount, { type: 'number', min: 0, step: '0.01', placeholder: '如 20（万元）' }), { hint: '流转至“已签约”时金额须大于 0' }) +
        field('跟进负责人', inputHtml('tf-follower', 'follower', t.follower, { placeholder: '负责人姓名' })) +
        '</div></form>';
      showModal({
        title: rec ? '编辑转化跟踪 · ' + rec.code : '新建转化跟踪',
        width: 'md',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="tf-save">' + (rec ? '保存修改' : '建立跟踪') + '</button>',
        onMount: function (modal, close) {
          if (rec) modal.querySelector('#tf-ach').disabled = true;
          var btn = modal.querySelector('#tf-save');
          btn.onclick = async function () {
            var v = formValues(modal.querySelector('#tf-form'));
            if (!v.achievementId) { toast('请选择关联成果', 'error'); return; }
            if (!v.partner) { toast('请输入对接单位', 'error'); return; }
            if (v.amount !== null && v.amount !== undefined && v.amount < 0) { toast('合同金额不能为负数', 'error'); return; }
            if (v.amount === null) v.amount = 0;
            setBtnLoading(btn, true, '保存中…');
            try {
              if (rec) await api.put('/api/transforms/' + rec.id, v);
              else await api.post('/api/transforms', v);
              toast(rec ? '转化跟踪已更新' : '转化跟踪已建立（状态：未启动）', 'success');
              close();
              st.tab = 'transforms';
              load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    function openStageModal(row) {
      var flow = (dd.transformFlow || {})[row.stage] || [];
      if (!flow.length) { toast('当前阶段“' + row.stage + '”已是终态，无可推进阶段', 'warn'); return; }
      showModal({
        title: '推进转化阶段 · ' + row.code,
        width: 'sm',
        html: '<div class="step-hint mb12">' + icon('info', 14) + '<span>当前阶段：' + badge(row.stage) + '；阶段沿“未启动 → 待对接 → 洽谈中 → 已签约 → 已落地 / 已终止”逐级推进，禁止越级。</span></div>' +
          field('目标阶段', selectHtml('ts-stage', 'stage', flow, flow[0], { required: true }), { req: true, hint: '进入“已签约”前需确保合同金额大于 0（当前金额 ' + money(row.amount) + ' 万元）' }),
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="ts-save">确认推进</button>',
        onMount: function (modal, close) {
          var btn = modal.querySelector('#ts-save');
          btn.onclick = async function () {
            var target = modal.querySelector('#ts-stage').value;
            setBtnLoading(btn, true, '推进中…');
            try {
              await api.put('/api/transforms/' + row.id + '/stage', { stage: target });
              toast('转化阶段已推进为“' + target + '”', 'success');
              close(); load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    function openFollows(row) {
      var html = '<div class="section-title">历史跟进记录</div><div id="fl-list">' + loadingHtml() + '</div>' +
        '<div class="section-title mt16">新增跟进记录</div>' +
        '<form id="fl-form"><div class="form-grid">' +
          field('跟进内容', textareaHtml('fl-content', 'content', '', { rows: 2, maxlength: 500, placeholder: '填写对接进展、沟通纪要等' }), { full: true, req: true }) +
          field('跟进人', inputHtml('fl-follower', 'follower', App.user.realName || '', { placeholder: '跟进人姓名' })) +
          field('备注', inputHtml('fl-remark', 'remark', '', { placeholder: '选填' })) +
        '</div></form>';
      showModal({
        title: '转化跟进 · ' + (row.achievementName || row.code),
        width: 'lg',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>关闭</button><button type="button" class="btn btn-primary" id="fl-add">添加跟进</button>',
        onMount: function (modal, close) {
          var listBox = modal.querySelector('#fl-list');
          async function refresh() {
            try {
              var list = await api.get('/api/transforms/' + row.id + '/follows');
              if (!list || !list.length) { listBox.innerHTML = emptyHtml('暂无跟进记录，首次跟进后转化单将自动推进为“待对接”'); return; }
              listBox.innerHTML = '<div class="timeline">' + list.map(function (f) {
                return '<div class="tl-item"><span class="tl-dot"></span>' +
                  '<div class="tl-time">' + fmt(f.followTime) + ' · 跟进人：' + esc(f.follower || '—') + '</div>' +
                  '<div class="tl-desc" style="margin-top:4px">' + esc(f.content || '') + (f.remark ? '<br><span class="muted small">备注：' + esc(f.remark) + '</span>' : '') + '</div></div>';
              }).join('') + '</div>';
            } catch (err) { listBox.innerHTML = errorHtml(err.message); }
          }
          refresh();
          var btn = modal.querySelector('#fl-add');
          btn.onclick = async function () {
            var content = modal.querySelector('#fl-content').value.trim();
            if (!content) { toast('请填写跟进内容', 'error'); return; }
            var body = {
              content: content,
              follower: modal.querySelector('#fl-follower').value.trim(),
              remark: modal.querySelector('#fl-remark').value.trim()
            };
            setBtnLoading(btn, true, '提交中…');
            try {
              await api.post('/api/transforms/' + row.id + '/follows', body);
              toast('跟进记录已添加', 'success');
              modal.querySelector('#fl-content').value = '';
              modal.querySelector('#fl-remark').value = '';
              refresh();
              load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var bodyHtml = '', pager = '', curPd = null;
        if (st.tab === 'achievements') {
          curPd = await api.get('/api/achievements?' + qs(st.ach));
          var achRows = (curPd.records || []).map(function (a) {
            var canConv = Number(a.convertible) === 1 && a.status !== '已作废';
            return '<tr>' +
              '<td><div class="cell-main mono">' + esc(a.code) + '</div><div class="cell-sub">' + fmtDate(a.obtainDate) + '</div></td>' +
              '<td><div class="cell-main">' + esc(a.name) + '</div><div class="cell-sub">' + esc(a.signUnit || '—') + '</div></td>' +
              '<td>' + badge(a.type) + '</td>' +
              '<td class="small"><div>' + esc(a.projectName || '—') + '</div><div class="cell-sub">' + esc(a.registrationCode || '') + ' · ' + esc(a.competitionName || '') + '</div></td>' +
              '<td class="text-center">' + (Number(a.convertible) === 1 ? badge('可转化') : '<span class="muted">否</span>') + '</td>' +
              '<td>' + badge(a.status) + '</td>' +
              '<td>' + (a.transformStage ? badge(a.transformStage) : '<span class="muted">—</span>') + '</td>' +
              '<td><div class="act">' +
                '<button type="button" class="btn btn-xs" data-act="ach-edit" data-id="' + a.id + '">编辑</button>' +
                (a.status === '已登记' ? '<button type="button" class="btn btn-xs btn-soft" data-act="ach-verify" data-id="' + a.id + '">核验</button>' : '') +
                (canConv ? '<button type="button" class="btn btn-xs btn-soft" data-act="to-tf" data-id="' + a.id + '">发起转化</button>' : '') +
                (a.status !== '已作废' ? '<button type="button" class="btn btn-xs btn-link warn" data-act="ach-void" data-id="' + a.id + '">作废</button>' : '') +
                (a.status === '已登记' ? '<button type="button" class="btn btn-xs btn-link danger" data-act="ach-del" data-id="' + a.id + '">删除</button>' : '') +
              '</div></td></tr>';
          }).join('');
          bodyHtml =
            '<div class="table-wrap"><table class="table"><thead><tr>' +
              '<th>成果编号 / 日期</th><th>成果名称 / 署名单位</th><th>类型</th><th>所属项目 / 竞赛</th><th class="text-center">可转化</th><th>状态</th><th>转化阶段</th><th>操作</th>' +
            '</tr></thead><tbody>' + (achRows || '<tr><td colspan="8">' + emptyHtml('暂无项目成果，点击右上角“登记成果”') + '</td></tr>') + '</tbody></table></div>' +
            pagerHtml(curPd, '项成果');
        } else {
          curPd = await api.get('/api/transforms?' + qs(st.tf));
          var tfRows = (curPd.records || []).map(function (t) {
            var flow = (dd.transformFlow || {})[t.stage] || [];
            var editable = t.stage !== '已落地' && t.stage !== '已终止';
            return '<tr>' +
              '<td><div class="cell-main mono">' + esc(t.code) + '</div><div class="cell-sub">' + fmt(t.createTime) + '</div></td>' +
              '<td><div class="cell-main">' + esc(t.achievementName || '—') + '</div><div class="cell-sub">' + esc(t.achievementType || '') + '</div></td>' +
              '<td class="small"><div>' + esc(t.projectName || '—') + '</div><div class="cell-sub">' + esc(t.registrationCode || '') + ' · ' + esc(t.competitionName || '') + '</div></td>' +
              '<td><div class="cell-main">' + esc(t.partner || '—') + '</div><div class="cell-sub">' + esc(t.mode || '') + '</div></td>' +
              '<td><b>' + money(t.amount) + '</b> <span class="muted small">万元</span></td>' +
              '<td>' + badge(t.stage) + '</td>' +
              '<td class="small">' + esc(t.followCount || 0) + ' 次<div class="cell-sub">' + (t.lastFollow ? fmt(t.lastFollow) : '—') + '</div></td>' +
              '<td><div class="act">' +
                '<button type="button" class="btn btn-xs btn-soft" data-act="tf-follow" data-id="' + t.id + '">跟进</button>' +
                (flow.length ? '<button type="button" class="btn btn-xs" data-act="tf-stage" data-id="' + t.id + '">推进阶段</button>' : '') +
                (editable ? '<button type="button" class="btn btn-xs" data-act="tf-edit" data-id="' + t.id + '">编辑</button>' : '') +
                '<button type="button" class="btn btn-xs btn-link danger" data-act="tf-del" data-id="' + t.id + '">删除</button>' +
              '</div></td></tr>';
          }).join('');
          bodyHtml =
            '<div class="table-wrap"><table class="table"><thead><tr>' +
              '<th>跟踪编号</th><th>关联成果</th><th>所属项目 / 竞赛</th><th>对接单位 / 方式</th><th>合同金额</th><th>阶段</th><th>跟进情况</th><th>操作</th>' +
            '</tr></thead><tbody>' + (tfRows || '<tr><td colspan="8">' + emptyHtml('暂无转化跟踪记录，点击右上角“新建转化跟踪”') + '</td></tr>') + '</tbody></table></div>' +
            pagerHtml(curPd, '条跟踪');
        }

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">成果库与转化</div>' +
          '<div class="page-desc">赛后成果（专利、软著、论文、获奖、注册、融资、原型）登记入库，可转化成果建立跟踪单并记录跟进，串成“成果 → 落地”链路</div></div>' +
          '<div class="page-actions">' +
            (st.tab === 'achievements'
              ? '<button type="button" class="btn btn-primary" id="ach-add">' + icon('plus', 15) + '登记成果</button>'
              : '<button type="button" class="btn btn-primary" id="tf-add">' + icon('plus', 15) + '新建转化跟踪</button>') +
          '</div></div>' +
          '<div class="card"><div class="tabs" style="padding:0 18px;margin-bottom:0;border-bottom:1px solid var(--border)">' +
            '<button type="button" class="tab-btn' + (st.tab === 'achievements' ? ' active' : '') + '" data-act="tab" data-tab="achievements">项目成果库</button>' +
            '<button type="button" class="tab-btn' + (st.tab === 'transforms' ? ' active' : '') + '" data-act="tab" data-tab="transforms">成果转化跟踪</button>' +
          '</div><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="ach-kw" placeholder="' + (st.tab === 'achievements' ? '成果名称 / 项目' : '成果 / 对接单位 / 编号') + '" value="' + esc(st.tab === 'achievements' ? st.ach.keyword : st.tf.keyword) + '"></div>' +
            (st.tab === 'achievements'
              ? '<select class="select" id="ach-type-q"><option value="">全部类型</option>' +
                  (dd.achievementTypes || []).map(function (x) { return '<option value="' + esc(x) + '"' + (st.ach.type === x ? ' selected' : '') + '>' + esc(x) + '</option>'; }).join('') + '</select>' +
                '<select class="select" id="ach-status-q"><option value="">全部状态</option>' +
                  ['已登记', '已核验', '已作废'].map(function (x) { return '<option value="' + x + '"' + (st.ach.status === x ? ' selected' : '') + '>' + x + '</option>'; }).join('') + '</select>' +
                '<select class="select" id="ach-conv-q"><option value="">是否可转化</option><option value="1"' + (st.ach.convertible === '1' ? ' selected' : '') + '>可转化</option><option value="0"' + (st.ach.convertible === '0' ? ' selected' : '') + '>不可转化</option></select>'
              : '<select class="select" id="tf-stage-q"><option value="">全部阶段</option>' +
                  (dd.transformStages || []).map(function (x) { return '<option value="' + esc(x) + '"' + (st.tf.stage === x ? ' selected' : '') + '>' + esc(x) + '</option>'; }).join('') + '</select>') +
            '<button type="button" class="btn btn-primary btn-sm" id="ach-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="ach-reset">重置</button>' +
          '</div>' + bodyHtml + '</div>';

        bindPager(main, curPd, function (p) {
          if (st.tab === 'achievements') st.ach.current = p; else st.tf.current = p;
          load();
        });

        main.onclick = async function (e) {
          var tabBtn = e.target.closest('[data-act="tab"]');
          if (tabBtn) { st.tab = tabBtn.getAttribute('data-tab'); load(); return; }
          if (e.target.closest('#ach-add')) { openAchForm(null); return; }
          if (e.target.closest('#tf-add')) { openTfForm(null, null); return; }
          if (e.target.closest('#ach-search')) {
            var kw = document.getElementById('ach-kw').value.trim();
            if (st.tab === 'achievements') {
              st.ach.keyword = kw;
              st.ach.type = document.getElementById('ach-type-q').value;
              st.ach.status = document.getElementById('ach-status-q').value;
              st.ach.convertible = document.getElementById('ach-conv-q').value;
              st.ach.current = 1;
            } else {
              st.tf.keyword = kw; st.tf.stage = document.getElementById('tf-stage-q').value; st.tf.current = 1;
            }
            load(); return;
          }
          if (e.target.closest('#ach-reset')) {
            if (st.tab === 'achievements') st.ach = { current: 1, size: 6, keyword: '', type: '', status: '', convertible: '' };
            else st.tf = { current: 1, size: 6, keyword: '', stage: '' };
            load(); return;
          }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var actType = act.getAttribute('data-act');
          var id = act.getAttribute('data-id');
          if (st.tab === 'achievements') {
            var a = (curPd.records || []).filter(function (x) { return String(x.id) === String(id); })[0];
            if (actType === 'ach-edit') { openAchForm(a); return; }
            if (actType === 'to-tf') { openTfForm(null, id); return; }
            if (actType === 'ach-verify') {
              try { await api.put('/api/achievements/' + id + '/verify'); toast('成果已核验', 'success'); load(); }
              catch (err) { toast(err.message, 'error'); }
              return;
            }
            if (actType === 'ach-void') {
              var okv = await confirmDialog('确定作废该成果吗？作废后不可再发起转化，且不可恢复。', { title: '作废成果', okText: '作废', danger: true });
              if (!okv) return;
              try { await api.put('/api/achievements/' + id + '/void'); toast('成果已作废', 'success'); load(); }
              catch (err) { toast(err.message, 'error'); }
              return;
            }
            if (actType === 'ach-del') {
              var okd = await confirmDialog('确定删除该成果吗？仅“已登记”且无转化跟踪记录的成果可删除。', { title: '删除成果', okText: '删除', danger: true });
              if (!okd) return;
              try { await api.del('/api/achievements/' + id); toast('成果已删除', 'success'); load(); }
              catch (err) { toast(err.message, 'error'); }
              return;
            }
          } else {
            var t = (curPd.records || []).filter(function (x) { return String(x.id) === String(id); })[0];
            if (!t) return;
            if (actType === 'tf-follow') { openFollows(t); return; }
            if (actType === 'tf-stage') { openStageModal(t); return; }
            if (actType === 'tf-edit') { openTfForm(t, null); return; }
            if (actType === 'tf-del') {
              var okt = await confirmDialog('确定删除该转化跟踪单吗？其全部跟进记录将一并删除。', { title: '删除转化跟踪', okText: '删除', danger: true });
              if (!okt) return;
              try { await api.del('/api/transforms/' + id); toast('转化跟踪已删除', 'success'); load(); }
              catch (err) { toast(err.message, 'error'); }
              return;
            }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '成果数据加载失败', 'ach-retry');
        var rb = document.getElementById('ach-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 统计报表 ---------------- */
function compReportHtml(r, dd) {
  var names = dd.materialTypeNames || {};
  function mapName(items) {
    return (items || []).map(function (x) { return { name: names[x.name] || x.name, value: x.value }; });
  }
  var assignBars = [
    { name: '已提交评分', value: r.assignSubmitted || 0 },
    { name: '待提交', value: r.assignPending || 0 },
    { name: '已退回', value: r.assignReturned || 0 }
  ];
  var materialBars = mapName(r.materialByType);
  var completeBars = [
    { name: '三类材料齐全', value: r.completeCount || 0 },
    { name: '材料不齐全', value: Math.max(0, (r.registrationCount || 0) - (r.completeCount || 0)) }
  ];
  return '<div class="card"><div class="card-hd"><h3>' + esc(r.competitionName || '') + ' · 运行报表</h3><div class="flex gap8">' + badge(r.competitionStatus) +
    '<span class="muted small">名额 ' + esc(r.registeredCount) + ' / ' + esc(r.quota) + '</span></div></div>' +
    '<div class="card-bd">' +
      '<div class="mini-stats">' +
        '<div class="mini-stat"><b>' + esc(r.registrationCount || 0) + '</b><span>报名项目数</span></div>' +
        '<div class="mini-stat"><b>' + esc(r.materialCount || 0) + '</b><span>已提交材料</span></div>' +
        '<div class="mini-stat"><b>' + esc(r.completeRate || 0) + '%</b><span>材料齐全率（' + esc(r.completeCount || 0) + ' 项）</span></div>' +
        '<div class="mini-stat"><b>' + esc(r.assignSubmitted || 0) + ' / ' + esc(r.assignTotal || 0) + '</b><span>已提交评分 / 指派</span></div>' +
      '</div>' +
      '<div class="grid-3 mt16">' +
        '<div><div class="section-title">学院报名分布</div>' + barList(r.byCollege) + '</div>' +
        '<div><div class="section-title">赛道报名分布</div>' + barList(r.byTrack, 'green') + '</div>' +
        '<div><div class="section-title">参赛组别分布</div>' + barList(r.byGroup, 'purple') + '</div>' +
      '</div>' +
      '<div class="grid-3 mt16">' +
        '<div><div class="section-title">项目阶段分布</div>' + barList(r.byStage, 'amber') + '</div>' +
        '<div><div class="section-title">报名状态分布</div>' + barList(r.byStatus, 'green') + '</div>' +
        '<div><div class="section-title">材料齐全度</div>' + barList(completeBars, 'green') + '</div>' +
      '</div>' +
      '<div class="grid-3 mt16">' +
        '<div><div class="section-title">材料类型分布</div>' + barList(materialBars, 'amber') + '</div>' +
        '<div><div class="section-title">形式审查结论分布</div>' + barList(r.reviewByConclusion, 'green') + '</div>' +
        '<div><div class="section-title">智能查重结论分布</div>' + barList(r.dupByConclusion, 'purple') + '</div>' +
      '</div>' +
      '<div class="grid-2 mt16">' +
        '<div><div class="section-title">评审指派与评分进度</div>' + barList(assignBars, 'green') +
          '<div class="small muted mt8">已提交评分单 ' + esc(r.scoreSubmitCount || 0) + ' 份；已合成成绩 ' + esc(r.resultCount || 0) + ' 项</div></div>' +
        '<div><div class="section-title">获奖等级结构</div>' + barList(r.awardStats, 'purple') +
          '<div class="small muted mt8">平均分 ' + esc(r.avgScore || 0) + ' · 最高分 ' + esc(r.maxScore || 0) + ' · 最低分 ' + esc(r.minScore || 0) + ' · 需复核项目 ' + esc(r.needRecheck || 0) + ' 项</div></div>' +
      '</div>' +
    '</div></div>';
}

PAGES.statistics = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问统计报表'); return; }
    main.innerHTML = loadingHtml('正在汇总多维统计报表…');
    try {
      var dd = dict();
      var res = await Promise.all([
        api.get('/api/statistics/overview'),
        api.get('/api/statistics/achievements'),
        fetchAllCompetitions()
      ]);
      var ov = res[0], ar = res[1], comps = res[2];
      var wl = ar.expertWorkload || [];
      var wlRows = wl.map(function (w) {
        return '<tr><td><div class="cell-main">' + esc(w.name) + '</div><div class="cell-sub">' + esc(w.code || '') + ' · ' + esc(w.unit || '—') + '</div></td>' +
          '<td class="small">' + esc(w.title || '—') + '</td><td>' + badge(w.status) + '</td>' +
          '<td class="text-center"><b>' + esc(w.assignCount || 0) + '</b></td><td class="text-center">' + esc(w.submittedCount || 0) + '</td>' +
          '<td class="text-center">' + esc(w.pendingCount || 0) + '</td><td class="text-center">' + esc(w.returnedCount || 0) + '</td></tr>';
      }).join('');
      var defComp = comps.find(function (c) { return c.status === '已公示' || c.status === '已结束'; }) || comps[0];
      var defCompId = defComp ? String(defComp.id) : '';
      var compOpts = comps.map(function (c) { return '<option value="' + c.id + '"' + (String(c.id) === defCompId ? ' selected' : '') + '>' + esc(c.code + ' · ' + c.name) + '</option>'; }).join('');

      main.innerHTML =
        '<div class="page-head"><div><div class="page-title">统计报表</div>' +
        '<div class="page-desc">竞赛运行总览、竞赛多维运行报表（学院 / 赛道 / 组别 / 阶段 / 材料 / 审查 / 查重 / 评审进度）与成果转化报表，指标口径与明细数据一致</div></div></div>' +
        '<div class="stat-grid">' +
          statCard('竞赛批次', ov.competitionCount, 'trophy', '') +
          statCard('报名项目', ov.registrationCount, 'users', 'green') +
          statCard('提交材料', ov.materialCount, 'folder', 'cyan') +
          statCard('注册学生', ov.studentCount, 'user', 'purple') +
          statCard('评审专家', ov.expertCount, 'expert', 'amber') +
          statCard('项目成果', ov.achievementCount, 'award', '') +
          statCard('转化跟踪单', ov.transformCount, 'trend', 'cyan', '签约金额 ' + money(ov.signAmount) + ' 万元') +
          statCard('AI 调用次数', ov.aiCallCount, 'robot', 'purple') +
        '</div>' +
        '<div class="grid-2 mt16">' +
          '<div class="card"><div class="card-hd"><h3>竞赛状态分布</h3></div><div class="card-bd">' + barList(ov.competitionStatus) + '</div></div>' +
          '<div class="card"><div class="card-hd"><h3>获奖等级结构</h3></div><div class="card-bd">' + donut(ov.awardStatus, ['#6b46c1', '#2456d6', '#0e7490', '#94a3b8']) + '</div></div>' +
        '</div>' +
        '<div class="card mt16"><div class="card-hd"><h3>竞赛运行多维报表</h3>' +
          '<div class="flex gap8"><select class="select" id="st-comp" style="height:32px;min-width:280px">' + compOpts + '</select>' +
          '<button type="button" class="btn btn-sm" id="st-refresh">' + icon('refresh', 14) + '刷新</button></div></div>' +
          '<div class="card-bd" id="comp-report-box">' + loadingHtml() + '</div></div>' +
        '<div class="card mt16"><div class="card-hd"><h3>项目成果转化报表</h3><span class="muted small">金额单位：万元</span></div><div class="card-bd">' +
          '<div class="mini-stats">' +
            '<div class="mini-stat"><b>' + esc(ar.achievementCount || 0) + '</b><span>成果总数</span></div>' +
            '<div class="mini-stat"><b>' + esc(ar.convertibleCount || 0) + '</b><span>可转化成果</span></div>' +
            '<div class="mini-stat"><b>' + esc(ar.transformCount || 0) + '</b><span>转化跟踪单</span></div>' +
            '<div class="mini-stat"><b>' + esc(ar.landedCount || 0) + '</b><span>已落地转化</span></div>' +
          '</div>' +
          '<div class="mini-stats mt12">' +
            '<div class="mini-stat"><b>' + money(ar.totalAmount) + '</b><span>合同总金额（万元）</span></div>' +
            '<div class="mini-stat"><b>' + money(ar.signedAmount) + '</b><span>已签约金额（万元）</span></div>' +
            '<div class="mini-stat"><b>' + esc(ar.signedCount || 0) + '</b><span>已签约项目数</span></div>' +
            '<div class="mini-stat"><b>' + (ar.transformCount ? Math.round((ar.landedCount || 0) / ar.transformCount * 100) : 0) + '%</b><span>转化落地率</span></div>' +
          '</div>' +
          '<div class="grid-2 mt16">' +
            '<div><div class="section-title">成果类型分布</div>' + barList(ar.byType) + '</div>' +
            '<div><div class="section-title">成果状态分布</div>' + barList(ar.byStatus, 'green') + '</div>' +
          '</div>' +
          '<div class="grid-2 mt16">' +
            '<div><div class="section-title">转化阶段分布</div>' + barList(ar.transformByStage, 'amber') + '</div>' +
            '<div><div class="section-title">转化方式分布</div>' + barList(ar.transformByMode, 'purple') + '</div>' +
          '</div>' +
          '<div class="section-title mt16">专家工作量</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr><th>专家</th><th>职称</th><th>状态</th><th class="text-center">已指派</th><th class="text-center">已提交</th><th class="text-center">在评</th><th class="text-center">已退回</th></tr></thead><tbody>' +
          (wlRows || '<tr><td colspan="7">' + emptyHtml('暂无专家工作量数据') + '</td></tr>') + '</tbody></table></div>' +
        '</div></div>';

      var box = document.getElementById('comp-report-box');
      async function loadCompReport() {
        var id = document.getElementById('st-comp').value;
        if (!id) { box.innerHTML = emptyHtml('暂无竞赛数据'); return; }
        box.innerHTML = loadingHtml('正在生成竞赛运行报表…');
        try {
          var r = await api.get('/api/statistics/competition/' + id);
          box.innerHTML = compReportHtml(r, dd);
        } catch (err) { box.innerHTML = errorHtml(err.message || '竞赛报表加载失败'); }
      }
      document.getElementById('st-comp').onchange = loadCompReport;
      document.getElementById('st-refresh').onclick = loadCompReport;
      await loadCompReport();
    } catch (e) {
      main.innerHTML = errorHtml(e.message || '统计报表加载失败', 'st-retry');
      var rb = document.getElementById('st-retry');
      if (rb) rb.onclick = function () { PAGES.statistics.render(main); };
    }
  }
};
