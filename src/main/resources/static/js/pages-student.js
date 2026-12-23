/* ==========================================================================
 * 学生端页面：竞赛报名、材料提交、成绩查询、成长历程
 * 作者：wx
 * ========================================================================== */

/* ---------------- 竞赛报名（学生） ---------------- */
PAGES.signup = {
  render: async function (main) {
    if (isAdmin()) { main.innerHTML = errorHtml('管理员账号不参与报名，请使用学生账号登录'); return; }
    var dd = dict();
    var st = { tab: 'list', keyword: '', type: '', status: '' };

    function trackSelectHtml(tracks) {
      return '<select class="select" id="sg-track" required><option value="">请选择赛道与参赛组别</option>' +
        tracks.map(function (t) {
          return '<option value="' + t.id + '">' + esc(t.name + ' · ' + t.groupName + '（限额 ' + (t.quota || 0) + '）') + '</option>';
        }).join('') + '</select>';
    }

    async function openSignup(c) {
      var tracks = [];
      try { tracks = await api.get('/api/competitions/' + c.id + '/tracks'); } catch (e) { toast(e.message, 'error'); return; }
      tracks = (tracks || []).filter(function (t) { return (t.status || '启用') !== '停用'; });
      if (!tracks.length) { toast('该竞赛暂未配置可用赛道，请联系竞赛管理员', 'warn'); return; }
      var u = App.user || {};
      var dd2 = dict();
      var defaultMembers = [
        { name: u.realName || '', studentNo: u.studentNo || '', role: '项目负责人', duty: '项目统筹与答辩' },
        { name: '', studentNo: '', role: '技术研发', duty: '' },
        { name: '', studentNo: '', role: '市场运营', duty: '' }
      ];
      var html = '<form id="sg-form" autocomplete="off">' +
        '<div class="step-hint mb12">' + icon('info', 14) + '<span>报名竞赛：<b>' + esc(c.name) + '</b>（' + esc(c.type) + ' · ' + esc(c.level) + '）' +
          '，报名截止 ' + fmt(c.signupEnd) + '，剩余名额 ' + esc(c.quotaLeft) + ' 个。' + (c.requirement ? '<br>参赛要求：' + esc(c.requirement) : '') + '</span></div>' +
        '<div class="form-grid">' +
          field('赛道与参赛组别', trackSelectHtml(tracks), { req: true, hint: '组别由所选赛道自动确定' }) +
          field('所属学院', selectHtml('sg-college', 'college', dd2.colleges || FALLBACK_COLLEGES, u.college || '', { required: true }), { req: true }) +
          field('项目名称', inputHtml('sg-name', 'projectName', '', { placeholder: '请输入项目名称（不少于 4 个字）', required: true }), { req: true }) +
          field('团队名称', inputHtml('sg-team', 'teamName', '', { placeholder: '如 智赛通团队' })) +
          field('项目负责人', inputHtml('sg-leader', 'leaderName', u.realName || '', { required: true }), { req: true }) +
          field('指导教师', inputHtml('sg-advisor', 'advisor', '', { placeholder: '多位教师用顿号分隔，最多 3 位' }), { hint: '指导教师不超过 3 位' }) +
          field('团队人数', inputHtml('sg-size', 'teamSize', 3, { type: 'number', min: 3, max: 15, required: true }), { req: true, hint: '团队 3—15 人，成员数量须与团队人数一致' }) +
          field('联系方式', inputHtml('sg-phone', 'contactPhone', u.phone || '', { placeholder: '项目负责人手机号' })) +
          field('项目阶段', selectHtml('sg-stage', 'stage', dd2.projectStages || [], (dd2.projectStages || ['创意构想'])[0], { required: true }), { req: true }) +
          field('项目简介', textareaHtml('sg-intro', 'intro', '', { rows: 4, maxlength: 2000, placeholder: '请简要介绍项目背景、核心内容、创新点与预期成果（不少于 80 字）' }), { full: true, req: true, hint: '<span id="sg-intro-count">已输入 0 字（不少于 80 字）</span>' }) +
        '</div>' +
        '<div class="section-title mt12" style="display:flex;align-items:center;justify-content:space-between">团队成员（3—15 人）' +
          '<button type="button" class="btn btn-xs btn-soft" id="sg-add-member">' + icon('plus', 12) + '添加成员</button></div>' +
        '<div id="sg-members">' + defaultMembers.map(function (m) { return memberRowHtml(m, dd2); }).join('') + '</div>' +
        '</form>';
      showModal({
        title: '竞赛报名 · ' + c.name,
        width: 'xl',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="sg-save">提交报名</button>',
        onMount: function (modal, close) {
          var introEl = modal.querySelector('#sg-intro');
          var countEl = modal.querySelector('#sg-intro-count');
          function updateCount() {
            var n = introEl.value.trim().length;
            countEl.textContent = '已输入 ' + n + ' 字（不少于 ' + ((dict().limits || {}).minIntroLen || 80) + ' 字）';
            countEl.style.color = n >= ((dict().limits || {}).minIntroLen || 80) ? 'var(--success)' : 'var(--muted)';
          }
          introEl.addEventListener('input', updateCount);
          var membersBox = modal.querySelector('#sg-members');
          var sizeInput = modal.querySelector('#sg-size');
          function syncRows(n) {
            var rows = membersBox.querySelectorAll('.member-row');
            var cur = rows.length;
            while (cur < n) {
              var roles = dd2.memberRoles || ['项目负责人', '技术研发', '市场运营', '财务管理', '视觉设计', '资料研究'];
              var div = document.createElement('div');
              div.innerHTML = memberRowHtml({ role: roles[Math.min(cur, roles.length - 1)] }, dd2);
              membersBox.appendChild(div.firstChild);
              cur++;
            }
            while (cur > n && cur > 3) {
              var list = membersBox.querySelectorAll('.member-row');
              list[list.length - 1].parentNode.removeChild(list[list.length - 1]);
              cur--;
            }
          }
          sizeInput.addEventListener('input', function () {
            var n = Number(sizeInput.value);
            if (n >= 3 && n <= 15) syncRows(n);
          });
          modal.querySelector('#sg-add-member').onclick = function () {
            var cur = membersBox.querySelectorAll('.member-row').length;
            if (cur >= 15) { toast('团队最多 15 人', 'warn'); return; }
            var roles = dd2.memberRoles || ['技术研发'];
            var div = document.createElement('div');
            div.innerHTML = memberRowHtml({ role: roles[Math.min(cur, roles.length - 1)] }, dd2);
            membersBox.appendChild(div.firstChild);
            sizeInput.value = membersBox.querySelectorAll('.member-row').length;
          };
          membersBox.addEventListener('click', function (e) {
            var del = e.target.closest('[data-act="del-member"]');
            if (!del) return;
            var row = del.closest('.member-row');
            if (membersBox.querySelectorAll('.member-row').length <= 3) { toast('团队至少 3 人，不能继续移除', 'warn'); return; }
            row.parentNode.removeChild(row);
            sizeInput.value = membersBox.querySelectorAll('.member-row').length;
          });
          var saveBtn = modal.querySelector('#sg-save');
          saveBtn.onclick = async function () {
            var tid = modal.querySelector('#sg-track').value;
            if (!tid) { toast('请选择赛道与参赛组别', 'error'); return; }
            var tr = tracks.filter(function (t) { return String(t.id) === String(tid); })[0];
            var v = formValues(modal.querySelector('#sg-form'));
            var members = collectMembers(modal, '#sg-members');
            if (!v.projectName || v.projectName.length < 4) { toast('项目名称不少于 4 个字', 'error'); return; }
            var minIntro = (dict().limits || {}).minIntroLen || 80;
            if (!v.intro || v.intro.length < minIntro) { toast('项目简介不少于 ' + minIntro + ' 个字，当前 ' + (v.intro ? v.intro.length : 0) + ' 个字', 'error'); return; }
            if (!v.teamSize || v.teamSize < 3 || v.teamSize > 15) { toast('团队人数须在 3—15 人之间', 'error'); return; }
            if (members.length !== v.teamSize) { toast('团队成员数量（' + members.length + '）须与团队人数（' + v.teamSize + '）一致', 'error'); return; }
            if (members.some(function (m) { return !m.name; })) { toast('请填写全部成员姓名', 'error'); return; }
            var body = {
              competitionId: c.id, trackId: tr.id, track: tr.name, groupName: tr.groupName,
              projectName: v.projectName, teamName: v.teamName, college: v.college, leaderName: v.leaderName,
              advisor: v.advisor || '', teamSize: v.teamSize, contactPhone: v.contactPhone || '', stage: v.stage,
              intro: v.intro, members: members
            };
            setBtnLoading(saveBtn, true, '提交报名中…');
            try {
              var data = await api.post('/api/registrations', body);
              toast('报名成功！请及时提交商业计划书、参赛 PPT 与佐证材料', 'success');
              close();
              go('/materials?reg=' + data.id);
            } catch (err) {
              toast(err.message || '报名失败', 'error');
              if (err.message && err.message.indexOf('名额已满') >= 0) { close(); load(); }
            } finally { setBtnLoading(saveBtn, false); }
          };
        }
      });
    }

    async function showRegDetail(id) {
      try {
        var reg = await api.get('/api/registrations/' + id);
        var members = await api.get('/api/registrations/' + id + '/members').catch(function () { return []; });
        var mats = await api.get('/api/materials/registration/' + id).catch(function () { return []; });
        var revs = await api.get('/api/form-reviews/by-registration/' + id).catch(function () { return []; });
        var memHtml = members.length ? '<table class="table"><thead><tr><th>姓名</th><th>学号</th><th>角色</th><th>分工</th></tr></thead><tbody>' +
          members.map(function (m) {
            return '<tr><td><b>' + esc(m.name) + '</b></td><td>' + esc(m.studentNo || '—') + '</td><td>' + esc(m.role || '—') + '</td><td>' + esc(m.duty || '—') + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('暂无成员');
        var matHtml = mats.length ? '<table class="table"><thead><tr><th>类型</th><th>文件</th><th>版本</th><th>状态</th><th>上传时间</th></tr></thead><tbody>' +
          mats.map(function (m) {
            return '<tr><td>' + esc(m.materialTypeName || m.materialType) + '</td><td>' + esc(m.originalName || m.fileName) + '</td><td>v' + esc(m.version) + '</td><td>' + badge(m.status) + '</td><td class="nowrap">' + fmt(m.uploadTime) + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('尚未提交材料');
        var revHtml = revs.length ? '<table class="table"><thead><tr><th>审查编号</th><th>结论</th><th>规则提示与意见</th><th>审查时间</th></tr></thead><tbody>' +
          revs.map(function (r) {
            return '<tr><td class="nowrap">' + esc(r.reviewNo) + '</td><td>' + badge(r.conclusion) + '</td>' +
              '<td class="small">' + esc(r.ruleTips || '—') + (r.opinion ? '<br>意见：' + esc(r.opinion) : '') + '</td><td class="nowrap">' + fmt(r.reviewTime) + '</td></tr>';
          }).join('') + '</tbody></table>' : emptyHtml('暂无形式审查记录');
        showModal({
          title: '我的报名 · ' + reg.code,
          width: 'lg',
          html: '<div class="kv-grid">' +
            kvHtml('项目名称', esc(reg.projectName)) + kvHtml('报名状态', badge(reg.status)) +
            kvHtml('所属竞赛', esc(reg.competitionName || '—')) + kvHtml('赛道 / 组别', esc(reg.track || '—') + ' / ' + esc(reg.groupName || '—')) +
            kvHtml('团队 / 学院', esc(reg.teamName || '—') + ' · ' + esc(reg.college || '—')) + kvHtml('负责人 / 指导教师', esc(reg.leaderName || '—') + ' / ' + esc(reg.advisor || '无')) +
            kvHtml('团队人数 / 阶段', esc(reg.teamSize) + ' 人 · ' + esc(reg.stage || '—')) + kvHtml('报名时间', fmt(reg.signupTime)) +
            kvHtml('最终得分 / 名次 / 奖项', esc(reg.finalScore === null || reg.finalScore === undefined ? '—' : reg.finalScore) +
              (reg.rankNo ? ' · 第 ' + reg.rankNo + ' 名' : '') + (reg.awardLevel ? ' · ' + esc(reg.awardLevel) : '')) +
            kvHtml('退回补正次数', esc(reg.returnCount || 0) + ' 次') +
            kvHtml('项目简介', esc(reg.intro || '—'), true) +
          '</div>' +
          '<div class="section-title mt16">团队成员（' + members.length + ' 人）</div><div class="table-wrap">' + memHtml + '</div>' +
          '<div class="section-title mt16">已提交材料（' + mats.length + ' 份）</div><div class="table-wrap">' + matHtml + '</div>' +
          '<div class="section-title mt16">形式审查记录（' + revs.length + ' 条）</div><div class="table-wrap">' + revHtml + '</div>',
          footer: '<button type="button" class="btn" data-modal-close>关闭</button>'
        });
      } catch (err) { toast(err.message, 'error'); }
    }

    async function openRegEdit(id) {
      try {
        var reg = await api.get('/api/registrations/' + id);
        if (reg.status !== '待审查' && reg.status !== '审查退回') { toast('仅“待审查”或“审查退回”状态可修改报名信息', 'warn'); return; }
        var members = await api.get('/api/registrations/' + id + '/members').catch(function () { return []; });
        if (!members.length) for (var i = 0; i < (reg.teamSize || 3); i++) members.push({ name: '', studentNo: '', role: i === 0 ? '项目负责人' : '技术研发', duty: '' });
        var dd2 = dict();
        var tracks = [];
        try { tracks = await api.get('/api/competitions/' + reg.competitionId + '/tracks'); } catch (e) { /* ignore */ }
        var trackOpts = (tracks || []).map(function (t) { return { value: t.id + '', label: t.name + ' · ' + t.groupName }; });
        var html = '<form id="sge-form" autocomplete="off"><div class="form-grid">' +
          field('项目名称', inputHtml('sge-name', 'projectName', reg.projectName, { required: true }), { req: true }) +
          field('团队名称', inputHtml('sge-team', 'teamName', reg.teamName || '')) +
          (trackOpts.length
            ? field('赛道与组别', selectHtml('sge-track', 'trackId', trackOpts, reg.trackId ? String(reg.trackId) : '', { required: true }), { req: true })
            : field('赛道', inputHtml('sge-trackname', 'track', reg.track || '', { required: true }), { req: true })) +
          field('参赛组别', inputHtml('sge-group', 'groupName', reg.groupName || '', { required: true }), { req: true }) +
          field('所属学院', selectHtml('sge-college', 'college', dd2.colleges || FALLBACK_COLLEGES, reg.college || '', { required: true }), { req: true }) +
          field('项目负责人', inputHtml('sge-leader', 'leaderName', reg.leaderName || '', { required: true }), { req: true }) +
          field('指导教师', inputHtml('sge-advisor', 'advisor', reg.advisor || '', { placeholder: '最多 3 位' })) +
          field('团队人数', inputHtml('sge-size', 'teamSize', reg.teamSize || 3, { type: 'number', min: 3, max: 15, required: true }), { req: true }) +
          field('联系方式', inputHtml('sge-phone', 'contactPhone', reg.contactPhone || '')) +
          field('项目阶段', selectHtml('sge-stage', 'stage', dd2.projectStages || [], reg.stage, { required: true }), { req: true }) +
          field('项目简介', textareaHtml('sge-intro', 'intro', reg.intro || '', { rows: 4, maxlength: 2000 }), { full: true, req: true, hint: '简介不少于 80 字；修改后项目将重新进入待审查' }) +
          '</div>' +
          '<div class="section-title mt12" style="display:flex;align-items:center;justify-content:space-between">团队成员（须与团队人数一致）' +
            '<button type="button" class="btn btn-xs btn-soft" id="sge-add-member">' + icon('plus', 12) + '添加成员</button></div>' +
          '<div id="sge-members">' + members.map(function (m) { return memberRowHtml(m, dd2); }).join('') + '</div>' +
          '</form>';
        showModal({
          title: '修改报名信息 · ' + reg.code,
          width: 'xl',
          html: html,
          footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="sge-save">保存修改</button>',
          onMount: function (modal, close) {
            var membersBox = modal.querySelector('#sge-members');
            modal.querySelector('#sge-add-member').onclick = function () {
              var div = document.createElement('div');
              var roles = dd2.memberRoles || ['技术研发'];
              div.innerHTML = memberRowHtml({ role: roles[Math.min(membersBox.querySelectorAll('.member-row').length, roles.length - 1)] }, dd2);
              membersBox.appendChild(div.firstChild);
              modal.querySelector('#sge-size').value = membersBox.querySelectorAll('.member-row').length;
            };
            membersBox.addEventListener('click', function (e) {
              var del = e.target.closest('[data-act="del-member"]');
              if (!del) return;
              var row = del.closest('.member-row');
              if (membersBox.querySelectorAll('.member-row').length <= 3) { toast('团队至少 3 人', 'warn'); return; }
              row.parentNode.removeChild(row);
              modal.querySelector('#sge-size').value = membersBox.querySelectorAll('.member-row').length;
            });
            var btn = modal.querySelector('#sge-save');
            btn.onclick = async function () {
              var v = formValues(modal.querySelector('#sge-form'));
              var mem = collectMembers(modal, '#sge-members');
              if (v.projectName.length < 4) { toast('项目名称不少于 4 个字', 'error'); return; }
              if (!v.intro || v.intro.length < ((dict().limits || {}).minIntroLen || 80)) { toast('项目简介不少于 80 个字', 'error'); return; }
              if (!v.teamSize || v.teamSize < 3 || v.teamSize > 15) { toast('团队人数须在 3—15 人之间', 'error'); return; }
              if (mem.length !== v.teamSize) { toast('团队成员数量（' + mem.length + '）须与团队人数（' + v.teamSize + '）一致', 'error'); return; }
              if (mem.some(function (m) { return !m.name; })) { toast('请填写全部成员姓名', 'error'); return; }
              var body = {
                competitionId: reg.competitionId, projectName: v.projectName, teamName: v.teamName || '', college: v.college,
                leaderName: v.leaderName, advisor: v.advisor || '', teamSize: v.teamSize, contactPhone: v.contactPhone || '',
                stage: v.stage, intro: v.intro, members: mem
              };
              if (trackOpts.length) {
                var tr = tracks.filter(function (t) { return String(t.id) === String(v.trackId); })[0];
                if (!tr) { toast('请选择赛道与组别', 'error'); return; }
                body.trackId = tr.id; body.track = tr.name; body.groupName = tr.groupName;
              } else {
                body.track = v.track || ''; body.groupName = v.groupName || '';
              }
              setBtnLoading(btn, true, '保存中…');
              try {
                await api.put('/api/registrations/' + id, body);
                toast('报名信息已更新，项目重新进入待审查', 'success');
                close(); load();
              } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
            };
          }
        });
      } catch (err) { toast(err.message, 'error'); }
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var myPd = await api.get('/api/registrations/my?' + qs({ current: 1, size: 100 }));
        var myRegs = myPd.records || [];
        var comps = [];
        if (st.tab === 'list') {
          comps = await fetchAllCompetitions({ keyword: st.keyword, type: st.type, status: st.status });
        }
        var body = '';

        if (st.tab === 'list') {
          var cards = comps.map(function (c) {
            var used = Number(c.registeredCount) || 0, total = Number(c.quota) || 0;
            var pct = total > 0 ? Math.min(100, Math.round(used / total * 100)) : 0;
            var mine = !!c.myRegistered;
            var open = !!c.signupOpen && !mine;
            return '<div class="comp-card">' +
              '<div class="comp-card-head"><div><div class="comp-name">' + esc(c.name) + '</div>' +
              '<div class="comp-code">' + esc(c.code) + ' · ' + esc(c.type) + ' · ' + esc(c.level) + '</div></div>' +
              '<div class="comp-tags">' + badge(c.status) + (mine ? badge('已报名') : '') + '</div></div>' +
              '<div class="comp-meta">' +
                '<div>报名时间：<b>' + fmt(c.signupStart) + ' ~ ' + fmt(c.signupEnd) + '</b></div>' +
                '<div>材料截止：<b>' + fmt(c.submitDeadline) + '</b></div>' +
                '<div>报名名额：<b>' + used + ' / ' + total + '（余 ' + esc(c.quotaLeft) + '）</b></div>' +
                '<div>赛道数量：<b>' + esc(c.trackCount || 0) + ' 条</b></div>' +
              '</div>' +
              '<div class="quota-bar"><i style="width:' + pct + '%"></i></div>' +
              (c.description ? '<div class="comp-desc clamp2" title="' + esc(c.description) + '">' + esc(c.description) + '</div>' : '') +
              (c.requirement ? '<div class="small muted">参赛要求：' + esc(c.requirement) + '</div>' : '') +
              (c.leaveNote ? '<div class="small muted">公假说明：' + esc(c.leaveNote) + '</div>' : '') +
              '<div class="comp-foot">' +
                '<span class="small muted">' + (mine ? '你已报名该竞赛，可在“我的报名”中查看' : (c.signupOpen ? '报名开放中，名额满后自动关闭' : '当前不可报名')) + '</span>' +
                (mine
                  ? '<button type="button" class="btn btn-sm btn-soft" data-act="mine">查看我的报名</button>'
                  : '<button type="button" class="btn btn-sm btn-primary" data-act="signup" data-id="' + c.id + '"' + (open ? '' : ' disabled') + '>' + (c.status === '已满' ? '名额已满' : (c.signupOpen ? '立即报名' : '不可报名')) + '</button>') +
              '</div></div>';
          }).join('');
          body = '<div class="card"><div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="su-kw" placeholder="搜索竞赛名称 / 编号" value="' + esc(st.keyword) + '"></div>' +
            '<select class="select" id="su-type"><option value="">全部类型</option>' +
              (dd.competitionTypes || []).map(function (t) { return '<option value="' + esc(t) + '"' + (st.type === t ? ' selected' : '') + '>' + esc(t) + '</option>'; }).join('') + '</select>' +
            '<select class="select" id="su-status"><option value="">全部状态</option>' +
              (dd.competitionStatusList || []).map(function (t) { return '<option value="' + esc(t) + '"' + (st.status === t ? ' selected' : '') + '>' + esc(t) + '</option>'; }).join('') + '</select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="su-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="su-reset">重置</button>' +
          '</div><div class="card-bd">' + (cards ? '<div class="comp-grid">' + cards + '</div>' : emptyHtml('暂无可查看的竞赛')) + '</div></div>';
        } else {
          var rows = myRegs.map(function (r) {
            return '<tr>' +
              '<td><div class="cell-main mono">' + esc(r.code) + '</div><div class="cell-sub">' + fmt(r.signupTime) + '</div></td>' +
              '<td><div class="cell-main">' + esc(r.projectName) + '</div><div class="cell-sub">' + esc(r.teamName || '—') + '</div></td>' +
              '<td class="small">' + esc(r.competitionName || '—') + '</td>' +
              '<td class="small">' + esc(r.track || '—') + ' / ' + esc(r.groupName || '') + '</td>' +
              '<td>' + badge(r.status) + (r.returnCount > 0 ? '<div class="cell-sub">退回 ' + r.returnCount + ' 次</div>' : '') +
                (r.formConclusion && r.formConclusion !== '通过' ? '<div class="cell-sub" style="color:var(--warning)">' + esc(r.formOpinion || r.formConclusion) + '</div>' : '') + '</td>' +
              '<td class="text-center">' + esc(r.materialCount || 0) + ' / 3</td>' +
              '<td class="small">' + (r.finalScore === null || r.finalScore === undefined ? '<span class="muted">—</span>' : '<b>' + esc(r.finalScore) + '</b>' + (r.awardLevel ? ' ' + badge(r.awardLevel) : '')) + '</td>' +
              '<td><div class="act">' +
                '<button type="button" class="btn btn-xs" data-act="detail" data-id="' + r.id + '">详情</button>' +
                ((r.status === '待审查' || r.status === '审查退回') ? '<button type="button" class="btn btn-xs" data-act="edit" data-id="' + r.id + '">修改</button>' : '') +
                (r.status !== '审查不通过' ? '<button type="button" class="btn btn-xs btn-soft" data-act="to-materials" data-id="' + r.id + '">提交材料</button>' : '') +
                (r.status === '待审查' || r.status === '审查退回' ? '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + r.id + '">撤回</button>' : '') +
              '</div></td></tr>';
          }).join('');
          body = '<div class="card"><div class="toolbar"><span class="muted small">共 ' + myRegs.length + ' 个报名项目；同一竞赛每人限报 1 项，被退回补正的项目可修改信息并重新提交材料</span>' +
            '<div class="grow"></div><button type="button" class="btn btn-sm btn-primary" id="su-golist">' + icon('plus', 14) + '继续报名</button></div>' +
            '<div class="table-wrap"><table class="table"><thead><tr>' +
              '<th>报名编号 / 时间</th><th>项目 / 团队</th><th>所属竞赛</th><th>赛道 / 组别</th><th>状态 / 审查意见</th><th class="text-center">材料</th><th>成绩 / 奖项</th><th>操作</th>' +
            '</tr></thead><tbody>' + (rows || '<tr><td colspan="8">' + emptyHtml('还没有报名记录，快去“竞赛列表”报名吧') + '</td></tr>') + '</tbody></table></div></div>';
        }

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">竞赛报名</div>' +
          '<div class="page-desc">浏览竞赛信息并在线报名；名额报满后系统自动关闭报名，请在报名截止前完成项目与团队信息登记</div></div>' +
          '<div class="page-actions"><a class="btn btn-sm" href="#/growth">' + icon('activity', 15) + '成长历程</a></div></div>' +
          '<div class="tabs">' +
            '<button type="button" class="tab-btn' + (st.tab === 'list' ? ' active' : '') + '" data-tab="list">竞赛列表</button>' +
            '<button type="button" class="tab-btn' + (st.tab === 'mine' ? ' active' : '') + '" data-tab="mine">我的报名（' + myRegs.length + '）</button>' +
          '</div>' + body;

        main.onclick = async function (e) {
          var tabBtn = e.target.closest('[data-tab]');
          if (tabBtn) { st.tab = tabBtn.getAttribute('data-tab'); load(); return; }
          if (e.target.closest('#su-golist')) { st.tab = 'list'; load(); return; }
          if (e.target.closest('#su-search')) {
            st.keyword = document.getElementById('su-kw').value.trim();
            st.type = document.getElementById('su-type').value;
            st.status = document.getElementById('su-status').value;
            load(); return;
          }
          if (e.target.closest('#su-reset')) { st.keyword = ''; st.type = ''; st.status = ''; load(); return; }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var t = act.getAttribute('data-act');
          if (t === 'mine') { st.tab = 'mine'; load(); return; }
          if (t === 'signup') {
            var cid = act.getAttribute('data-id');
            var comp = comps.filter(function (x) { return String(x.id) === String(cid); })[0];
            if (comp) openSignup(comp);
            return;
          }
          var id = act.getAttribute('data-id');
          if (t === 'detail') { showRegDetail(id); return; }
          if (t === 'edit') { openRegEdit(id); return; }
          if (t === 'to-materials') { go('/materials?reg=' + id); return; }
          if (t === 'del') {
            var ok = await confirmDialog('确定撤回该报名吗？仅“待审查”或“审查退回”状态可撤回，撤回后名额将释放。', { title: '撤回报名', okText: '撤回', danger: true });
            if (!ok) return;
            try { await api.del('/api/registrations/' + id); toast('报名已撤回', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '竞赛列表加载失败', 'su-retry');
        var rb = document.getElementById('su-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 材料提交（学生） ---------------- */
PAGES.materials = {
  render: async function (main, params) {
    if (isAdmin()) { main.innerHTML = errorHtml('管理员请在“资料提取”中查看与导出材料'); return; }
    var dd = dict();
    var initialReg = params && params.reg ? Number(params.reg) : null;
    var selectedId = initialReg;

    async function load() {
      main.innerHTML = loadingHtml('正在加载材料提交信息…');
      try {
        var myPd = await api.get('/api/registrations/my?' + qs({ current: 1, size: 100 }));
        var regs = myPd.records || [];
        if (!regs.length) {
          main.innerHTML = '<div class="page-head"><div><div class="page-title">材料提交</div><div class="page-desc">上传商业计划书（Word）、参赛 PPT（PDF）与佐证材料，截止时间后自动锁定</div></div></div>' +
            '<div class="card"><div class="card-bd">' + emptyHtml('你还没有报名项目，请先完成竞赛报名') +
            '<div class="text-center mt12"><a class="btn btn-primary" href="#/signup">去竞赛报名</a></div></div></div>';
          return;
        }
        var reg = regs.filter(function (r) { return r.id === selectedId; })[0];
        if (!reg) { reg = regs[0]; selectedId = reg.id; }
        var arr = await Promise.all([
          api.get('/api/materials/lock/' + reg.id),
          api.get('/api/materials/registration/' + reg.id),
          api.get('/api/form-reviews/by-registration/' + reg.id).catch(function () { return []; })
        ]);
        var lock = arr[0] || { locked: false, tip: '' };
        var mats = arr[1] || [];
        var revs = arr[2] || [];
        var latestRev = revs.length ? revs[revs.length - 1] : null;
        var locked = !!lock.locked || reg.status === '审查不通过';
        var regOpts = regs.map(function (r) { return r.code + ' · ' + (r.projectName || ''); });

        var cards = (dd.materialTypes || ['BP', 'PPT', 'PROOF']).map(function (type) {
          var typeName = (dd.materialTypeNames || {})[type] || type;
          var exts = ((dd.materialExtRules || {})[type] || []);
          var m = null;
          mats.forEach(function (x) { if (x.materialType === type && (!m || Number(x.version) > Number(m.version))) m = x; });
          var accept = exts.map(function (x) { return '.' + x; }).join(',');
          var statusNote = '';
          if (m) {
            statusNote = '<div class="flex gap8 wrap">' + badge(m.status) + (m.reviewComment ? '<span class="small" style="color:var(--warning)">审核意见：' + esc(m.reviewComment) + '</span>' : '') + '</div>';
          }
          var disabled = locked || reg.status === '审查不通过';
          return '<div class="mat-card">' +
            '<div class="mat-card-head"><div class="mat-ic ' + type + '">' + (type === 'BP' ? 'WORD' : (type === 'PPT' ? 'PDF' : 'PROOF')) + '</div>' +
              '<div><div class="mat-title">' + esc(typeName) + '</div>' +
              '<div class="mat-rule">支持格式：.' + exts.join(' / .') + ' · 单文件 ≤ 50 MB</div></div></div>' +
            '<div class="mat-file">' +
              (m
                ? '<div class="fname">' + esc(m.originalName || m.fileName) + '</div>' +
                  '<div>版本 v' + esc(m.version) + ' · ' + fileSize(m.fileSize) + ' · 上传于 ' + fmt(m.uploadTime) + '</div>' + statusNote
                : '<div class="muted">尚未提交' + esc(typeName) + '</div><div class="small muted">点击下方按钮选择文件上传；同类材料再次上传将覆盖原文件并生成新版本</div>') +
            '</div>' +
            '<div class="upload-progress" id="prog-' + type + '"><i></i></div>' +
            '<div class="mat-actions">' +
              '<button type="button" class="btn btn-sm ' + (m ? 'btn-soft' : 'btn-primary') + '" data-upload="' + type + '"' + (disabled ? ' disabled title="材料已锁定或不允许提交"' : '') + '>' +
                icon(disabled ? 'lock' : 'upload', 14) + (m ? '重新上传' : '上传文件') + '</button>' +
              (m ? '<button type="button" class="btn btn-sm" data-download="' + m.id + '" data-name="' + esc(m.originalName || m.fileName) + '">' + icon('download', 14) + '下载</button>' : '') +
              (m && !locked ? '<button type="button" class="btn btn-sm btn-link danger" data-delete="' + m.id + '">删除</button>' : '') +
            '</div>' +
            '<input type="file" class="hidden" id="file-' + type + '" data-filetype="' + type + '" accept="' + accept + '">' +
          '</div>';
        }).join('');

        var returnBanner = (latestRev && latestRev.conclusion !== '通过')
          ? '<div class="lock-banner locked" style="margin-bottom:16px">' + icon('alert', 18) + '<div><b>形式审查结论：' + esc(latestRev.conclusion) + '</b>' +
            (latestRev.returnCount >= 0 ? '（累计退回补正 ' + esc(reg.returnCount || 0) + ' / ' + esc((dd.limits || {}).maxReturnCount || 3) + ' 次）' : '') +
            '<div class="small" style="margin-top:2px">' + esc(latestRev.ruleTips || '') + (latestRev.opinion ? '；审查意见：' + esc(latestRev.opinion) : '') + '</div></div></div>'
          : '';

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">材料提交</div>' +
          '<div class="page-desc">上传商业计划书（Word）、参赛 PPT（PDF）与佐证材料；同类材料覆盖上传自动升级版本号，超过截止时间后禁止修改或重复上传</div></div>' +
          '<div class="page-actions">' +
            '<select class="select" id="mat-reg" style="min-width:280px">' + regOpts.map(function (label, idx) {
              return '<option value="' + regs[idx].id + '"' + (regs[idx].id === reg.id ? ' selected' : '') + '>' + esc(label) + '</option>';
            }).join('') + '</select>' +
            '<a class="btn btn-sm" href="#/growth">' + icon('activity', 15) + '成长历程</a>' +
          '</div></div>' +
          '<div class="card mb16"><div class="card-bd" style="padding:14px 18px">' +
            '<div class="flex gap12 wrap">' +
              '<div class="grow"><div class="flex gap8 wrap"><b style="font-size:15px">' + esc(reg.projectName) + '</b>' + badge(reg.status) +
                '<span class="muted small mono">' + esc(reg.code) + '</span></div>' +
                '<div class="small muted mt8">竞赛：' + esc(reg.competitionName || '—') + ' · 赛道：' + esc(reg.track || '—') + ' / ' + esc(reg.groupName || '—') +
                ' · 团队：' + esc(reg.teamName || '—') + ' · 负责人：' + esc(reg.leaderName || '—') + '</div></div>' +
              '<div class="text-right small muted">' + (lock && lock.tip ? esc(lock.tip) : '') + '</div>' +
            '</div></div></div>' +
          returnBanner +
          '<div class="lock-banner' + (locked ? ' locked' : '') + '">' + icon(locked ? 'lock' : 'unlock', 18) +
            '<div><b>' + (locked ? '材料已锁定' : '材料提交开放中') + '</b>：' + esc(lock.tip || (locked ? '已超过材料提交截止时间或竞赛进入评审阶段，禁止上传、修改与删除材料' : '截止时间前可覆盖上传，版本号自动 +1')) + '</div></div>' +
          '<div class="mat-grid">' + cards + '</div>' +
          '<div class="step-hint mt16">' + icon('info', 15) + '<span>格式校验：商业计划书仅支持 Word（.doc / .docx）；参赛 PPT 仅支持 PDF（.pdf）；佐证材料支持 PDF / Word / 图片 / ZIP。系统同时在前端与后端校验文件格式与大小，超过截止时间后后端将拒绝一切上传与修改请求。</span></div>';

        main.onchange = async function (e) {
          if (e.target.id === 'mat-reg') {
            selectedId = Number(e.target.value);
            load();
            return;
          }
          if (e.target.matches && e.target.matches('input[type="file"][data-filetype]')) {
            var input = e.target;
            var type = input.getAttribute('data-filetype');
            var typeName = (dd.materialTypeNames || {})[type] || type;
            var exts = ((dd.materialExtRules || {})[type] || []);
            var file = input.files && input.files[0];
            if (!file) return;
            var ext = (file.name.split('.').pop() || '').toLowerCase();
            if (exts.indexOf(ext) < 0) {
              toast(typeName + '格式不符合要求，仅支持：.' + exts.join(' / .') + '（当前文件：.' + ext + '）', 'error');
              input.value = '';
              return;
            }
            if (file.size > 50 * 1024 * 1024) {
              toast('文件大小不能超过 50 MB（当前 ' + fileSize(file.size) + '）', 'error');
              input.value = '';
              return;
            }
            var prog = document.getElementById('prog-' + type);
            var upBtn = main.querySelector('[data-upload="' + type + '"]');
            if (prog) prog.classList.add('show');
            if (upBtn) { setBtnLoading(upBtn, true, '上传中…'); }
            var fd = new FormData();
            fd.append('file', file);
            try {
              var saved = await api.upload('/api/materials/upload?' + qs({ registrationId: reg.id, materialType: type }), fd);
              toast(typeName + '上传成功（第 ' + saved.version + ' 版）', 'success');
            } catch (err) {
              toast(err.message || '上传失败', 'error');
            } finally {
              if (prog) prog.classList.remove('show');
              if (upBtn) setBtnLoading(upBtn, false);
              input.value = '';
              load();
            }
          }
        };

        main.onclick = async function (e) {
          var up = e.target.closest('[data-upload]');
          if (up) {
            if (up.disabled) return;
            var type = up.getAttribute('data-upload');
            var inp = document.getElementById('file-' + type);
            if (inp) inp.click();
            return;
          }
          var dl = e.target.closest('[data-download]');
          if (dl) {
            downloadFile('/api/materials/' + dl.getAttribute('data-download') + '/download', dl.getAttribute('data-name'));
            return;
          }
          var del = e.target.closest('[data-delete]');
          if (del) {
            var ok = await confirmDialog('确定删除该材料吗？删除后可重新上传；超过截止时间后将禁止删除。', { title: '删除材料', okText: '删除', danger: true });
            if (!ok) return;
            try { await api.del('/api/materials/' + del.getAttribute('data-delete')); toast('材料已删除', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '材料信息加载失败', 'mat-retry');
        var rb = document.getElementById('mat-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 成绩查询与复核申请（学生） ---------------- */
PAGES.myresults = {
  render: async function (main) {
    if (isAdmin()) { main.innerHTML = errorHtml('学生端成绩查询仅对学生账号开放，管理员请使用“成绩与复核”'); return; }
    async function load() {
      main.innerHTML = loadingHtml('正在加载我的成绩…');
      try {
        var arr = await Promise.all([
          api.get('/api/results/my?' + qs({ current: 1, size: 50 })),
          api.get('/api/appeals?' + qs({ current: 1, size: 50 }))
        ]);
        var pd = arr[0], apd = arr[1];
        var results = pd.records || [], appeals = apd.records || [];
        var awardCount = results.filter(function (r) { return r.awardLevel && r.awardLevel !== '未获奖'; }).length;
        var best = 0;
        results.forEach(function (r) { if (Number(r.finalScore) > best) best = Number(r.finalScore); });

        var resRows = results.map(function (r) {
          return '<tr>' +
            '<td><div class="cell-main">' + esc(r.projectName || '—') + '</div><div class="cell-sub">' + esc(r.registrationCode || '') + ' · ' + esc(r.competitionName || '') + '</div></td>' +
            '<td class="small">' + esc(r.track || '—') + ' / ' + esc(r.groupName || '') + '</td>' +
            '<td class="text-center">' + esc(r.expertCount) + '</td>' +
            '<td class="small nowrap">' + esc(r.minScore) + ' / ' + esc(r.maxScore) + '（差 ' + esc(r.diff) + '）</td>' +
            '<td><b style="font-size:15px">' + esc(r.finalScore) + '</b></td>' +
            '<td class="text-center">第 ' + esc(r.rankNo) + ' / ' + esc(r.groupTotal) + ' 名</td>' +
            '<td>' + badge(r.awardLevel) + '</td>' +
            '<td>' + badge(r.consistency) + '</td>' +
            '<td><div class="act">' +
              '<button type="button" class="btn btn-xs" data-act="detail" data-id="' + results.indexOf(r) + '">成绩明细</button>' +
              '<button type="button" class="btn btn-xs btn-soft" data-act="appeal" data-id="' + r.registrationId + '" data-name="' + esc(r.projectName || '') + '">申请复核</button>' +
            '</div></td></tr>';
        }).join('');
        var apRows = appeals.map(function (a) {
          return '<tr>' +
            '<td><div class="cell-main mono">' + esc(a.code) + '</div><div class="cell-sub">' + fmt(a.applyTime) + '</div></td>' +
            '<td><div class="cell-main">' + esc(a.projectName || '—') + '</div><div class="cell-sub">' + esc(a.registrationCode || '') + ' · ' + esc(a.competitionName || '') + '</div></td>' +
            '<td class="small" style="max-width:220px">' + esc(a.reason || '') + '</td>' +
            '<td>' + badge(a.status) + '</td>' +
            '<td class="small">' + (a.reply || '<span class="muted">—</span>') + '</td>' +
            '<td class="nowrap small">' + (a.handleTime ? fmt(a.handleTime) : '—') + '</td></tr>';
        }).join('');

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">成绩查询</div>' +
          '<div class="page-desc">查看本人参赛项目的最终得分、组内排名与获奖等级；竞赛公示后如对成绩有疑问可提交复核申请</div></div>' +
          '<div class="page-actions"><a class="btn btn-sm" href="#/growth">' + icon('activity', 15) + '成长历程</a></div></div>' +
          '<div class="stat-grid">' +
            statCard('成绩记录', results.length, 'star', '') +
            statCard('获奖项目', awardCount, 'award', 'amber') +
            statCard('最高得分', results.length ? best.toFixed(2) : '—', 'trend', 'green') +
            statCard('复核申请', appeals.length, 'alert', 'purple') +
          '</div>' +
          '<div class="card mt16"><div class="card-hd"><h3>我的成绩</h3><span class="muted small">专家评分明细仅管理员可见，学生端展示合成结果</span></div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>参赛项目 / 竞赛</th><th>赛道 / 组别</th><th class="text-center">专家数</th><th>最低 / 最高（分差）</th><th>最终得分</th><th>组内名次</th><th>获奖等级</th><th>一致性</th><th>操作</th>' +
          '</tr></thead><tbody>' + (resRows || '<tr><td colspan="9">' + emptyHtml('暂无成绩记录，竞赛成绩合成并公示后可在此查看') + '</td></tr>') + '</tbody></table></div></div>' +
          '<div class="card"><div class="card-hd"><h3>我的复核申请</h3></div>' +
          '<div class="table-wrap"><table class="table"><thead><tr><th>申请编号 / 时间</th><th>项目 / 竞赛</th><th>复核理由</th><th>状态</th><th>处理意见</th><th>处理时间</th></tr></thead><tbody>' +
          (apRows || '<tr><td colspan="6">' + emptyHtml('暂无复核申请') + '</td></tr>') + '</tbody></table></div></div>';

        main.onclick = function (e) {
          var det = e.target.closest('[data-act="detail"]');
          if (det) {
            var r = results[Number(det.getAttribute('data-id'))];
            if (!r) return;
            showModal({
              title: '成绩明细 · ' + (r.projectName || ''),
              width: 'md',
              html: '<div class="kv-grid">' +
                kvHtml('项目名称', esc(r.projectName || '—')) + kvHtml('所属竞赛', esc(r.competitionName || '—')) +
                kvHtml('赛道 / 组别', esc(r.track || '—') + ' / ' + esc(r.groupName || '')) + kvHtml('评审专家数', esc(r.expertCount) + ' 位' + (Number(r.removeExtreme) === 1 ? '（已去极值）' : '')) +
                kvHtml('最低分 / 最高分', esc(r.minScore) + ' / ' + esc(r.maxScore)) + kvHtml('最大分差', esc(r.diff) + ' 分') +
                kvHtml('最终得分', '<b>' + esc(r.finalScore) + ' 分</b>') + kvHtml('组内名次', '第 ' + esc(r.rankNo) + ' / ' + esc(r.groupTotal) + ' 名') +
                kvHtml('获奖等级', badge(r.awardLevel)) + kvHtml('一致性判定', badge(r.consistency)) +
                kvHtml('合成时间', fmt(r.calcTime), true) +
                '</div>' + (r.consistency === '需复核' ? '<div class="step-hint mt12">' + icon('alert', 14) + '<span>该项目组内专家分差超过 20 分，已标记“需复核”，竞赛组委会将进行复核。如有疑问也可提交成绩复核申请。</span></div>' : ''),
              footer: '<button type="button" class="btn" data-modal-close>关闭</button>'
            });
            return;
          }
          var ap = e.target.closest('[data-act="appeal"]');
          if (ap) {
            var regId = ap.getAttribute('data-id');
            var pname = ap.getAttribute('data-name');
            showModal({
              title: '申请成绩复核',
              width: 'sm',
              html: '<form id="apf-form">' +
                '<div class="step-hint mb12">' + icon('info', 14) + '<span>项目：<b>' + esc(pname) + '</b>。复核申请提交后由管理员受理或驳回，处理结果可在此查看。</span></div>' +
                field('复核理由', textareaHtml('apf-reason', 'reason', '', { rows: 4, maxlength: 500, placeholder: '请说明需要复核的具体内容，如专家评分记录、分差或成绩计算等（必填）' }), { req: true }) +
                '</form>',
              footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="apf-save">提交申请</button>',
              onMount: function (modal, close) {
                var btn = modal.querySelector('#apf-save');
                btn.onclick = async function () {
                  var reason = modal.querySelector('#apf-reason').value.trim();
                  if (!reason) { toast('请填写复核理由', 'error'); return; }
                  setBtnLoading(btn, true, '提交中…');
                  try {
                    await api.post('/api/appeals', { registrationId: Number(regId), reason: reason });
                    toast('复核申请已提交，请等待管理员处理', 'success');
                    close(); load();
                  } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
                };
              }
            });
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '成绩查询加载失败', 'mr-retry');
        var rb = document.getElementById('mr-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 成长历程（学生） ---------------- */
PAGES.growth = {
  render: async function (main) {
    if (isAdmin()) { main.innerHTML = errorHtml('成长历程为学生端个人中心功能，请使用学生账号查看'); return; }
    main.innerHTML = loadingHtml('正在整理你的参赛成长历程…');
    try {
      var d = await api.get('/api/registrations/growth');
      var s = d.stats || {};
      var projects = d.projects || [];
      var timeline = d.timeline || [];
      var stu = d.student || {};

      var projHtml = projects.map(function (p) {
        var matChips = (p.materials || []).map(function (m) {
          return '<span class="badge cyan" style="margin:0 4px 4px 0">' + esc(m.materialTypeName || m.materialType) + ' · ' + esc(m.originalName || '') + ' v' + esc(m.version) + '</span>';
        }).join('');
        var achChips = (p.achievements || []).map(function (a) {
          return '<span class="badge purple" style="margin:0 4px 4px 0">' + esc(a.name) + ' · ' + esc(a.type) + ' · ' + esc(a.status) + '</span>';
        }).join('');
        return '<div class="project-card">' +
          '<div class="flex between wrap gap8" style="align-items:flex-start">' +
            '<div><div class="flex gap8 wrap"><b style="font-size:14px">' + esc(p.projectName) + '</b>' + badge(p.status) + (p.awardLevel ? badge(p.awardLevel) : '') + '</div>' +
            '<div class="small muted mt8">' + esc(p.code) + ' · ' + esc(p.competitionName || '') + ' · ' + esc(p.track || '') + ' / ' + esc(p.groupName || '') + '</div>' +
            '<div class="small muted mt8">团队：' + esc(p.teamName || '—') + ' · 阶段：' + esc(p.stage || '—') + ' · 报名时间：' + fmt(p.signupTime) + '</div></div>' +
            '<div class="text-right">' +
              (p.finalScore !== null && p.finalScore !== undefined ? '<div><b style="font-size:18px;color:var(--primary)">' + esc(p.finalScore) + '</b> <span class="small muted">分</span></div>' : '<div class="small muted">暂无成绩</div>') +
              (p.rankNo ? '<div class="small muted">组内第 ' + esc(p.rankNo) + ' 名</div>' : '') +
            '</div>' +
          '</div>' +
          (matChips || achChips ? '<div class="mt12"><div class="small muted" style="margin-bottom:4px">提交材料</div>' + (matChips || '<span class="muted small">暂无</span>') + '</div>' : '') +
          (achChips ? '<div class="mt8"><div class="small muted" style="margin-bottom:4px">项目成果</div>' + achChips + '</div>' : '') +
        '</div>';
      }).join('');

      var tlHtml = timeline.map(function (t) {
        return '<div class="tl-item"><span class="tl-dot"></span>' +
          '<div class="tl-time">' + esc(t.timeText || fmt(t.time)) + '</div>' +
          '<div class="tl-title">' + badge(t.type || '参赛记录') + '</div>' +
          '<div class="tl-desc">' + esc(t.content || '') + '</div></div>';
      }).join('');

      main.innerHTML =
        '<div class="page-head"><div><div class="page-title">成长历程</div>' +
        '<div class="page-desc">记录你的每一次报名、每一份材料、每一次评审与每一项成果，串成完整的参赛成长轨迹</div></div></div>' +
        '<div class="growth-hero"><div class="avatar">' + esc(initial(stu.realName || stu.username)) + '</div>' +
          '<div><h2>' + esc(stu.realName || '同学') + ' 的参赛成长历程</h2>' +
          '<p>' + esc(stu.college || '—') + ' · 学号 ' + esc(stu.studentNo || '—') + ' · 账号 ' + esc(stu.username || '—') + '</p></div>' +
          '<div class="growth-hero-stats">' +
            '<div><b>' + esc(s.projectCount || 0) + '</b><span>参赛项目</span></div>' +
            '<div><b>' + esc(s.awardCount || 0) + '</b><span>获奖项目</span></div>' +
            '<div><b>' + esc(s.materialCount || 0) + '</b><span>提交材料</span></div>' +
            '<div><b>' + esc(s.achievementCount || 0) + '</b><span>项目成果</span></div>' +
          '</div></div>' +
        '<div class="stat-grid mt16">' +
          statCard('历史参赛项目', s.projectCount || 0, 'trophy', '') +
          statCard('获奖项目数', s.awardCount || 0, 'award', 'amber', s.bestAward && s.bestAward !== '暂无' ? '最高奖项：' + s.bestAward : '') +
          statCard('累计提交材料', s.materialCount || 0, 'folder', 'cyan') +
          statCard('最高得分', Number(s.bestScore) > 0 ? Number(s.bestScore).toFixed(2) : '—', 'star', 'green') +
        '</div>' +
        '<div class="grid-2 mt16" style="align-items:start">' +
          '<div class="card"><div class="card-hd"><h3>历史参赛作品与参与记录</h3><span class="muted small">' + projects.length + ' 个项目</span></div>' +
            '<div class="card-bd">' + (projHtml || emptyHtml('暂无参赛项目，快去报名参加学科竞赛吧')) + '</div></div>' +
          '<div class="card"><div class="card-hd"><h3>成长时间线</h3><span class="muted small">' + timeline.length + ' 条记录</span></div>' +
            '<div class="card-bd">' + (tlHtml ? '<div class="timeline">' + tlHtml + '</div>' : emptyHtml('暂无时间线记录')) + '</div></div>' +
        '</div>';
    } catch (e) {
      main.innerHTML = errorHtml(e.message || '成长历程加载失败', 'gr-retry');
      var rb = document.getElementById('gr-retry');
      if (rb) rb.onclick = function () { PAGES.growth.render(main); };
    }
  }
};
