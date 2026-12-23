/* ==========================================================================
 * 系统设置（用户管理、操作日志）与个人中心
 * 作者：wx
 * ========================================================================== */
PAGES.settings = {
  render: async function (main) {
    if (!isAdmin()) { main.innerHTML = errorHtml('无权限访问系统设置'); return; }
    var dd = dict();
    var st = {
      tab: 'users',
      users: { current: 1, size: 8, keyword: '', role: '', status: '' },
      logs: { current: 1, size: 10, keyword: '' }
    };

    function openUserForm(rec) {
      var u = rec || { username: '', realName: '', role: 'STUDENT', college: '', studentNo: '', phone: '', email: '', status: 1 };
      var html = '<form id="us-form" autocomplete="off"><div class="form-grid">' +
        field('登录账号', inputHtml('us-username', 'username', u.username, { placeholder: '字母/数字/下划线，3-20 位', required: true }), { req: true }) +
        field('真实姓名', inputHtml('us-realName', 'realName', u.realName, { placeholder: '请输入真实姓名', required: true }), { req: true }) +
        (rec ? '' : field('初始口令', inputHtml('us-password', 'password', 'Aa!123', { type: 'text', placeholder: '默认 Aa!123' }), { req: false, hint: '6-32 位，不含空格；留空则使用默认口令 Aa!123' })) +
        field('角色', selectHtml('us-role', 'role', [{ value: 'STUDENT', label: '学生' }, { value: 'ADMIN', label: '管理员' }], u.role || 'STUDENT', { required: true }), { req: true }) +
        field('所属学院', selectHtml('us-college', 'college', dd.colleges || FALLBACK_COLLEGES, u.college || '', { placeholder: '不限定 / 不设置' })) +
        field('学号', inputHtml('us-studentNo', 'studentNo', u.studentNo || '', { placeholder: '学生学号（选填）' })) +
        field('手机号', inputHtml('us-phone', 'phone', u.phone || '', { placeholder: '11 位手机号' })) +
        field('电子邮箱', inputHtml('us-email', 'email', u.email || '', { type: 'email', placeholder: 'name@example.edu.cn' })) +
        field('账号状态', selectHtml('us-status', 'status', [{ value: 1, label: '启用' }, { value: 0, label: '停用' }], u.status === undefined ? 1 : u.status)) +
        '</div></form>';
      showModal({
        title: rec ? '编辑用户 · ' + rec.username : '新增用户',
        width: 'md',
        html: html,
        footer: '<button type="button" class="btn" data-modal-close>取消</button><button type="button" class="btn btn-primary" id="us-save">' + (rec ? '保存修改' : '创建用户') + '</button>',
        onMount: function (modal, close) {
          var btn = modal.querySelector('#us-save');
          btn.onclick = async function () {
            var v = formValues(modal.querySelector('#us-form'));
            var initPwd = (v.password || '').trim();
            if (!rec && !/^[A-Za-z0-9_]{3,20}$/.test(v.username || '')) { toast('登录账号需为 3-20 位字母、数字或下划线', 'error'); return; }
            if (!rec && initPwd && !/^\S{6,32}$/.test(initPwd)) { toast('初始口令需为 6-32 位且不能包含空格（留空默认 Aa!123）', 'error'); return; }
            if (!v.realName) { toast('请输入真实姓名', 'error'); return; }
            var body = { realName: v.realName, role: v.role, college: v.college, studentNo: v.studentNo, phone: v.phone, email: v.email, status: Number(v.status) };
            if (!rec) { body.username = v.username; body.password = initPwd || 'Aa!123'; }
            setBtnLoading(btn, true, '保存中…');
            try {
              if (rec) await api.put('/api/users/' + rec.id, body);
              else await api.post('/api/users', body);
              toast(rec ? '用户信息已更新' : '用户创建成功', 'success');
              close(); load();
            } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          };
        }
      });
    }

    async function load() {
      main.innerHTML = loadingHtml();
      try {
        var bodyHtml = '', curPd = null;
        if (st.tab === 'users') {
          curPd = await api.get('/api/users?' + qs(st.users));
          var rows = (curPd.records || []).map(function (u) {
            var locked = u.lockUntil && new Date(String(u.lockUntil).replace(' ', 'T')) > new Date();
            return '<tr>' +
              '<td><div class="cell-main mono">' + esc(u.username) + '</div><div class="cell-sub">UID ' + esc(u.id) + '</div></td>' +
              '<td><div class="cell-main">' + esc(u.realName) + '</div></td>' +
              '<td>' + badge(u.role === 'ADMIN' ? '管理员' : '学生') + '</td>' +
              '<td class="small">' + esc(u.college || '—') + '</td>' +
              '<td class="small">' + esc(u.studentNo || '—') + '</td>' +
              '<td class="small">' + esc(u.phone || '—') + '<br><span class="muted">' + esc(u.email || '') + '</span></td>' +
              '<td>' + (Number(u.status) === 1 ? badge('启用') : badge('停用')) + '</td>' +
              '<td class="small">失败 ' + esc(u.failCount || 0) + ' 次' + (locked ? '<div class="cell-sub" style="color:var(--danger)">锁定至 ' + fmt(u.lockUntil) + '</div>' : '') + '</td>' +
              '<td class="small nowrap">' + (u.lastLogin ? fmt(u.lastLogin) : '<span class="muted">从未登录</span>') + '</td>' +
              '<td><div class="act">' +
                '<button type="button" class="btn btn-xs" data-act="edit" data-id="' + u.id + '">编辑</button>' +
                '<button type="button" class="btn btn-xs" data-act="reset" data-id="' + u.id + '" data-name="' + esc(u.username) + '">重置口令</button>' +
                '<button type="button" class="btn btn-xs" data-act="toggle" data-id="' + u.id + '" data-status="' + (Number(u.status) === 1 ? 0 : 1) + '" data-name="' + esc(u.username) + '">' + (Number(u.status) === 1 ? '停用' : '启用') + '</button>' +
                '<button type="button" class="btn btn-xs btn-link danger" data-act="del" data-id="' + u.id + '" data-name="' + esc(u.username) + '">删除</button>' +
              '</div></td></tr>';
          }).join('');
          bodyHtml = '<div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="us-kw" placeholder="账号 / 姓名 / 学号 / 手机号" value="' + esc(st.users.keyword) + '"></div>' +
            '<select class="select" id="us-role-q"><option value="">全部角色</option>' +
              '<option value="ADMIN"' + (st.users.role === 'ADMIN' ? ' selected' : '') + '>管理员</option>' +
              '<option value="STUDENT"' + (st.users.role === 'STUDENT' ? ' selected' : '') + '>学生</option></select>' +
            '<select class="select" id="us-status-q"><option value="">全部状态</option>' +
              '<option value="1"' + (st.users.status === '1' ? ' selected' : '') + '>启用</option>' +
              '<option value="0"' + (st.users.status === '0' ? ' selected' : '') + '>停用</option></select>' +
            '<button type="button" class="btn btn-primary btn-sm" id="us-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="us-reset">重置</button>' +
            '<div class="grow"></div>' +
            '<button type="button" class="btn btn-primary btn-sm" id="us-add">' + icon('plus', 14) + '新增用户</button>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr>' +
            '<th>登录账号</th><th>姓名</th><th>角色</th><th>所属学院</th><th>学号</th><th>联系方式</th><th>状态</th><th>登录安全</th><th>最近登录</th><th>操作</th>' +
          '</tr></thead><tbody>' + (rows || '<tr><td colspan="10">' + emptyHtml('暂无用户') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(curPd, '个用户');
        } else {
          curPd = await api.get('/api/system/logs?' + qs(st.logs));
          var rows2 = (curPd.records || []).map(function (l) {
            return '<tr>' +
              '<td class="small nowrap">' + fmt(l.createTime) + '</td>' +
              '<td><b>' + esc(l.username || 'system') + '</b></td>' +
              '<td>' + badge(l.action || '操作') + '</td>' +
              '<td class="small" style="max-width:560px;word-break:break-all">' + esc(l.detail || '—') + '</td></tr>';
          }).join('');
          bodyHtml = '<div class="toolbar">' +
            '<div class="search-box">' + icon('search', 15) + '<input class="input" id="lg-kw" placeholder="操作人 / 动作 / 详情关键字" value="' + esc(st.logs.keyword) + '"></div>' +
            '<button type="button" class="btn btn-primary btn-sm" id="lg-search">' + icon('search', 14) + '查询</button>' +
            '<button type="button" class="btn btn-sm" id="lg-reset">重置</button>' +
            '<div class="grow"></div><span class="muted small">所有写操作自动记录，供竞赛过程审计追溯</span>' +
          '</div>' +
          '<div class="table-wrap"><table class="table"><thead><tr><th>操作时间</th><th>操作人</th><th>动作</th><th>详情</th></tr></thead><tbody>' +
          (rows2 || '<tr><td colspan="4">' + emptyHtml('暂无操作日志') + '</td></tr>') + '</tbody></table></div>' +
          pagerHtml(curPd, '条日志');
        }

        main.innerHTML =
          '<div class="page-head"><div><div class="page-title">系统设置</div>' +
          '<div class="page-desc">管理用户账号、角色与状态，查看操作日志；默认口令 Aa!123，连续 5 次登录失败锁定 15 分钟</div></div></div>' +
          '<div class="card"><div class="tabs" style="padding:0 18px;margin-bottom:0;border-bottom:1px solid var(--border)">' +
            '<button type="button" class="tab-btn' + (st.tab === 'users' ? ' active' : '') + '" data-act="tab" data-tab="users">用户管理</button>' +
            '<button type="button" class="tab-btn' + (st.tab === 'logs' ? ' active' : '') + '" data-act="tab" data-tab="logs">操作日志</button>' +
          '</div>' + bodyHtml + '</div>';

        bindPager(main, curPd, function (p) {
          if (st.tab === 'users') st.users.current = p; else st.logs.current = p;
          load();
        });

        main.onclick = async function (e) {
          var tabBtn = e.target.closest('[data-act="tab"]');
          if (tabBtn) { st.tab = tabBtn.getAttribute('data-tab'); load(); return; }
          if (e.target.closest('#us-add')) { openUserForm(null); return; }
          if (e.target.closest('#us-search')) {
            st.users.keyword = document.getElementById('us-kw').value.trim();
            st.users.role = document.getElementById('us-role-q').value;
            st.users.status = document.getElementById('us-status-q').value;
            st.users.current = 1; load(); return;
          }
          if (e.target.closest('#us-reset')) { st.users = { current: 1, size: 8, keyword: '', role: '', status: '' }; load(); return; }
          if (e.target.closest('#lg-search')) {
            st.logs.keyword = document.getElementById('lg-kw').value.trim();
            st.logs.current = 1; load(); return;
          }
          if (e.target.closest('#lg-reset')) { st.logs = { current: 1, size: 10, keyword: '' }; load(); return; }
          var act = e.target.closest('[data-act]');
          if (!act) return;
          var t = act.getAttribute('data-act');
          var id = act.getAttribute('data-id');
          var name = act.getAttribute('data-name') || '';
          if (t === 'edit') {
            var row = (curPd.records || []).filter(function (x) { return String(x.id) === String(id); })[0];
            if (row) openUserForm(row);
            return;
          }
          if (t === 'reset') {
            var okr = await confirmDialog('确定将用户「' + name + '」的登录口令重置为默认口令 Aa!123 并解除锁定吗？', { title: '重置登录口令', okText: '重置' });
            if (!okr) return;
            try { await api.put('/api/users/' + id + '/reset-password'); toast('口令已重置为 Aa!123', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
            return;
          }
          if (t === 'toggle') {
            var target = act.getAttribute('data-status');
            var okt = await confirmDialog('确定' + (Number(target) === 1 ? '启用' : '停用') + '用户「' + name + '」吗？' + (Number(target) === 0 ? '停用后该用户将无法登录。' : ''), { title: '调整账号状态', okText: '确认', danger: Number(target) === 0 });
            if (!okt) return;
            try { await api.put('/api/users/' + id + '/status?status=' + target); toast('账号已' + (Number(target) === 1 ? '启用' : '停用'), 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
            return;
          }
          if (t === 'del') {
            var okd = await confirmDialog('确定删除用户「' + name + '」吗？存在报名记录的用户无法删除。', { title: '删除用户', okText: '删除', danger: true });
            if (!okd) return;
            try { await api.del('/api/users/' + id); toast('用户已删除', 'success'); load(); }
            catch (err) { toast(err.message, 'error'); }
          }
        };
      } catch (e) {
        main.innerHTML = errorHtml(e.message || '系统设置加载失败', 'st-set-retry');
        var rb = document.getElementById('st-set-retry');
        if (rb) rb.onclick = load;
      }
    }
    await load();
  }
};

/* ---------------- 个人中心 ---------------- */
PAGES.profile = {
  render: async function (main) {
    main.innerHTML = loadingHtml('正在加载个人资料…');
    try {
      var me = await api.get('/api/auth/me');
      App.user = Object.assign({}, App.user || {}, me);
      localStorage.setItem('wx_user', JSON.stringify(App.user));
      var dd = dict();
      var isAdminUser = me.role === 'ADMIN';
      main.innerHTML =
        '<div class="page-head"><div><div class="page-title">个人中心</div>' +
        '<div class="page-desc">维护个人资料与登录口令；' + (isAdminUser ? '管理员账号负责竞赛发布、审查、评审与系统设置' : '学生账号可报名竞赛、提交材料并查看成长历程') + '</div></div></div>' +
        '<div class="grid-2" style="align-items:start">' +
          '<div class="card"><div class="card-hd"><h3>基本资料</h3><span class="muted small">' + (isAdminUser ? '管理员' : '学生') + ' · UID ' + esc(me.id) + '</span></div>' +
            '<div class="card-bd"><form id="pf-form" autocomplete="off"><div class="form-grid">' +
              field('登录账号', '<input class="input" value="' + esc(me.username) + '" disabled>') +
              field('角色', '<input class="input" value="' + esc(isAdminUser ? '系统管理员' : '学生') + '" disabled>') +
              field('真实姓名', inputHtml('pf-realName', 'realName', me.realName || '', { placeholder: '请输入真实姓名', required: true }), { req: true }) +
              field('所属学院', selectHtml('pf-college', 'college', dd.colleges || FALLBACK_COLLEGES, me.college || '', { placeholder: '请选择学院' })) +
              field('学号', inputHtml('pf-studentNo', 'studentNo', me.studentNo || '', { placeholder: '学号（学生填写）' })) +
              field('手机号', inputHtml('pf-phone', 'phone', me.phone || '', { placeholder: '11 位手机号' })) +
              field('电子邮箱', inputHtml('pf-email', 'email', me.email || '', { type: 'email', placeholder: 'name@example.edu.cn' }), { full: true }) +
              '</div><div class="flex gap8 mt16"><button type="button" class="btn btn-primary" id="pf-save">保存基本资料</button>' +
              '<button type="button" class="btn" id="pf-reload">还原</button></div></form></div></div>' +
          '<div class="card"><div class="card-hd"><h3>修改登录口令</h3><span class="muted small">口令采用加盐摘要存储</span></div>' +
            '<div class="card-bd"><form id="pw-form" autocomplete="off"><div class="form-grid">' +
              field('当前口令', '<input class="input" type="password" id="pw-old" placeholder="请输入当前登录口令" autocomplete="current-password">', { full: true, req: true }) +
              field('新口令', '<input class="input" type="password" id="pw-new" placeholder="6-32 位，不含空格">', { req: true }) +
              field('确认新口令', '<input class="input" type="password" id="pw-confirm" placeholder="再次输入新口令">', { req: true }) +
              '</div><div class="step-hint mt12">' + icon('info', 14) + '<span>新口令长度 6-32 位，不能包含空格；修改成功后请牢记新口令，管理员重置口令后恢复为默认口令 Aa!123。</span></div>' +
              '<div class="flex gap8 mt16"><button type="button" class="btn btn-primary" id="pw-save">修改登录口令</button></div></form></div></div>' +
        '</div>';

      main.onclick = async function (e) {
        if (e.target.closest('#pf-reload')) { PAGES.profile.render(main); return; }
        if (e.target.closest('#pf-save')) {
          var btn = e.target.closest('#pf-save');
          var realName = document.getElementById('pf-realName').value.trim();
          if (!realName) { toast('请输入真实姓名', 'error'); return; }
          var body = {
            realName: realName,
            college: document.getElementById('pf-college').value,
            studentNo: document.getElementById('pf-studentNo').value.trim(),
            phone: document.getElementById('pf-phone').value.trim(),
            email: document.getElementById('pf-email').value.trim()
          };
          if (body.phone && !/^1\d{10}$/.test(body.phone)) { toast('请输入正确的 11 位手机号码', 'error'); return; }
          setBtnLoading(btn, true, '保存中…');
          try {
            var updated = await api.put('/api/auth/profile', body);
            App.user = Object.assign({}, App.user, updated || body);
            localStorage.setItem('wx_user', JSON.stringify(App.user));
            toast('个人资料已更新', 'success');
            renderShell();
            handleRoute();
          } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn, false); }
          return;
        }
        if (e.target.closest('#pw-save')) {
          var btn2 = e.target.closest('#pw-save');
          var oldP = document.getElementById('pw-old').value;
          var newP = document.getElementById('pw-new').value;
          var cfm = document.getElementById('pw-confirm').value;
          if (!oldP) { toast('请输入当前口令', 'error'); return; }
          if (!/^\S{6,32}$/.test(newP)) { toast('新口令需为 6-32 位且不能包含空格', 'error'); return; }
          if (newP !== cfm) { toast('两次输入的新口令不一致', 'error'); return; }
          if (newP === oldP) { toast('新口令不能与当前口令相同', 'error'); return; }
          setBtnLoading(btn2, true, '提交中…');
          try {
            await api.put('/api/auth/password', { oldPassword: oldP, newPassword: newP });
            toast('登录口令修改成功，下次登录请使用新口令', 'success');
            document.getElementById('pw-old').value = '';
            document.getElementById('pw-new').value = '';
            document.getElementById('pw-confirm').value = '';
          } catch (err) { toast(err.message, 'error'); } finally { setBtnLoading(btn2, false); }
        }
      };
    } catch (e) {
      main.innerHTML = errorHtml(e.message || '个人资料加载失败', 'pf-retry');
      var rb = document.getElementById('pf-retry');
      if (rb) rb.onclick = function () { PAGES.profile.render(main); };
    }
  }
};
