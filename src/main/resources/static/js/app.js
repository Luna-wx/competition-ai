/* ==========================================================================
 * 应用入口：登录注册、角色化导航框架与前端路由 —— 作者：wx
 * ========================================================================== */
var PAGES = window.PAGES || (window.PAGES = {});
window.PAGES = PAGES;

var MENUS = {
  ADMIN: [
    { group: '工作台', items: [{ key: 'dashboard', label: '首页看板', icon: 'dashboard' }] },
    {
      group: '竞赛组织', items: [
        { key: 'competitions', label: '竞赛发布', icon: 'trophy' },
        { key: 'registrations', label: '报名管理', icon: 'users' },
        { key: 'reviews', label: '形式审查与查重', icon: 'check' },
        { key: 'archive', label: '资料提取', icon: 'folder' }
      ]
    },
    {
      group: '评审管理', items: [
        { key: 'experts', label: '评审专家', icon: 'expert' },
        { key: 'assignments', label: '专家指派', icon: 'layers' },
        { key: 'scores', label: '评审打分', icon: 'star' },
        { key: 'results', label: '成绩与复核', icon: 'award' }
      ]
    },
    {
      group: '成果与统计', items: [
        { key: 'achievements', label: '成果库与转化', icon: 'trend' },
        { key: 'statistics', label: '统计报表', icon: 'chart' }
      ]
    },
    {
      group: '智能与系统', items: [
        { key: 'ai', label: 'Spring AI 助手', icon: 'robot' },
        { key: 'apiconfig', label: 'API 配置中心', icon: 'key' },
        { key: 'settings', label: '系统设置', icon: 'settings' },
        { key: 'profile', label: '个人中心', icon: 'user' }
      ]
    }
  ],
  STUDENT: [
    {
      group: '工作台', items: [
        { key: 'dashboard', label: '首页看板', icon: 'dashboard' },
        { key: 'signup', label: '竞赛报名', icon: 'trophy' },
        { key: 'materials', label: '材料提交', icon: 'upload' }
      ]
    },
    {
      group: '我的记录', items: [
        { key: 'myresults', label: '成绩查询', icon: 'award' },
        { key: 'growth', label: '成长历程', icon: 'activity' }
      ]
    },
    { group: '智能服务', items: [
      { key: 'ai', label: 'Spring AI 助手', icon: 'robot' },
      { key: 'apiconfig', label: 'API 配置中心', icon: 'key' }
    ] },
    { group: '账户', items: [{ key: 'profile', label: '个人中心', icon: 'user' }] }
  ]
};

function isAdmin() {
  return App.user && App.user.role === 'ADMIN';
}
function getMenus() {
  return isAdmin() ? MENUS.ADMIN : MENUS.STUDENT;
}
function dict() {
  return App.dict || {};
}
function findMenuItem(key) {
  var found = null;
  getMenus().forEach(function (g) {
    g.items.forEach(function (it) {
      if (it.key === key) found = it;
    });
  });
  return found;
}

/** 跳转路由（hash 路由） */
function go(path) {
  var target = '#' + (path.charAt(0) === '/' ? path : '/' + path);
  if (location.hash === target) handleRoute();
  else location.hash = target;
}

function parseHash() {
  var h = location.hash.replace(/^#\/?/, '');
  var qi = h.indexOf('?');
  var key = qi >= 0 ? h.slice(0, qi) : h;
  var params = {};
  if (qi >= 0) {
    new URLSearchParams(h.slice(qi + 1)).forEach(function (v, k) { params[k] = v; });
  }
  return { key: key || 'dashboard', params: params };
}

/* ---------------- 登录 / 注册页 ---------------- */
function renderLogin(mode) {
  var app = document.getElementById('app');
  var root = document.getElementById('modal-root');
  if (root) root.innerHTML = '';
  var colleges = (App.dict && App.dict.colleges) || FALLBACK_COLLEGES;
  var collegeOpts = '<option value="">请选择所属学院（选填）</option>' + colleges.map(function (c) {
    return '<option value="' + esc(c) + '">' + esc(c) + '</option>';
  }).join('');

  app.innerHTML = '<div class="login-page">' +
    '<div class="login-visual">' +
      '<div class="login-brand">' +
        '<span style="width:34px;height:34px;border-radius:9px;background:rgba(255,255,255,.18);display:flex;align-items:center;justify-content:center">' +
          icon('trophy', 18) + '</span>' +
        '<span>创新创业学院 · 竞赛评审与成果转化平台</span>' +
      '</div>' +
      '<div class="login-hero">' +
        '<div class="login-hero-tag">' + icon('sparkles', 13) + ' Spring Boot 3.5 + Spring AI 1.0</div>' +
        '<h1>基于 Spring Boot 与 Spring AI 的<br>学科竞赛管理服务系统</h1>' +
        '<p>面向高校学科竞赛“发布—报名—材料—审查—评审—成绩—成果转化”全流程，以 Spring AI 智能体为核心亮点，' +
          '为竞赛组织者与参赛学生提供规范、高效、可追溯的一体化在线服务。</p>' +
        '<div class="login-features">' +
          '<div class="login-feature"><div class="lf-ic">' + icon('robot', 15) + '</div><b>Spring AI 智能体</b><span>智能问答 · 通知润色 · 申报书建议 · 路演提示词</span></div>' +
          '<div class="login-feature"><div class="lf-ic">' + icon('lock', 15) + '</div><b>材料截止锁</b><span>Word / PDF / 佐证材料校验与截止后自动锁定</span></div>' +
          '<div class="login-feature"><div class="lf-ic">' + icon('award', 15) + '</div><b>五维评审合成</b><span>专家回避指派 · 去极值合成 · 分组排名与公示</span></div>' +
        '</div>' +
      '</div>' +
      '<div class="login-foot">作者：wx &nbsp;·&nbsp; 学科竞赛管理服务系统 V2.0 &nbsp;·&nbsp; 课程期末大作业</div>' +
    '</div>' +
    '<div class="login-panel"><div class="login-card">' +
      '<h2 id="login-card-title">欢迎登录</h2>' +
      '<p class="login-sub" id="login-card-sub">请使用系统账号登录竞赛管理服务系统</p>' +
      '<div class="login-tabs">' +
        '<button type="button" class="login-tab' + (mode !== 'register' ? ' active' : '') + '" data-login-tab="login">账号登录</button>' +
        '<button type="button" class="login-tab' + (mode === 'register' ? ' active' : '') + '" data-login-tab="register">学生注册</button>' +
      '</div>' +
      '<div class="login-error" id="login-error"></div>' +
      /* 登录表单 */
      '<form id="login-form" class="' + (mode === 'register' ? 'hidden' : '') + '" autocomplete="off">' +
        '<div class="login-field"><label>登录账号</label>' +
          '<input id="login-username" name="username" placeholder="请输入登录账号，如 admin / student01" autocomplete="username"></div>' +
        '<div class="login-field"><label>登录口令</label>' +
          '<input id="login-password" name="password" type="password" placeholder="请输入登录口令" autocomplete="current-password"></div>' +
        '<button type="submit" id="login-submit" class="btn btn-primary btn-lg btn-block" style="margin-top:6px">登 录</button>' +
        '<div class="login-tip">' +
          '默认管理员：<code>admin</code> / <code>Aa!123</code><br>' +
          '默认学生：<code>student01</code> ~ <code>student08</code> / <code>Aa!123</code><br>' +
          '连续 5 次口令错误将锁定账号 15 分钟' +
        '</div>' +
      '</form>' +
      /* 注册表单 */
      '<form id="register-form" class="' + (mode === 'register' ? '' : 'hidden') + '" autocomplete="off">' +
        '<div class="login-row">' +
          '<div class="login-field"><label>登录账号</label><input id="reg-username" name="username" placeholder="学号或自定义账号"></div>' +
          '<div class="login-field"><label>真实姓名</label><input id="reg-realName" name="realName" placeholder="请输入姓名"></div>' +
        '</div>' +
        '<div class="login-field"><label>登录口令</label><input id="reg-password" name="password" type="password" placeholder="6-32 位，不含空格（如 123456）"></div>' +
        '<div class="login-row">' +
          '<div class="login-field"><label>所属学院（选填）</label><select id="reg-college" name="college">' + collegeOpts + '</select></div>' +
          '<div class="login-field"><label>学号（选填）</label><input id="reg-studentNo" name="studentNo" placeholder="请输入学号"></div>' +
        '</div>' +
        '<div class="login-field"><label>手机号码（选填）</label><input id="reg-phone" name="phone" placeholder="11 位手机号"></div>' +
        '<div class="login-field"><label>电子邮箱（选填）</label><input id="reg-email" name="email" type="email" placeholder="name@example.edu.cn"></div>' +
        '<button type="submit" id="reg-submit" class="btn btn-primary btn-lg btn-block">注册学生账号</button>' +
        '<div class="login-tip">注册成功后使用该账号登录；比赛报名、材料提交、成长历程等学生端功能在登录后可见。</div>' +
      '</form>' +
      '<div class="login-copy">© 2026 学科竞赛管理服务系统 · 作者 wx · Spring Boot + Spring AI</div>' +
    '</div></div>' +
    '<div class="login-tools">' +
      '<button type="button" class="icon-btn" data-appearance="toggle-theme" title="切换深浅色模式" aria-label="切换深浅色模式">' + icon('moon', 17) + '</button>' +
      '<button type="button" class="icon-btn" data-appearance="open-panel" title="外观与背景设置" aria-label="外观与背景设置">' + icon('palette', 17) + '</button>' +
    '</div>' +
  '</div>';

  function showError(msg) {
    var box = document.getElementById('login-error');
    if (!box) return;
    if (msg) { box.textContent = msg; box.classList.add('show'); }
    else { box.textContent = ''; box.classList.remove('show'); }
  }
  function switchTab(tab) {
    showError('');
    var isReg = tab === 'register';
    document.getElementById('login-form').classList.toggle('hidden', isReg);
    document.getElementById('register-form').classList.toggle('hidden', !isReg);
    document.getElementById('login-card-title').textContent = isReg ? '学生账号注册' : '欢迎登录';
    document.getElementById('login-card-sub').textContent = isReg ? '填写在校信息完成学生账号注册，注册后即可报名参赛' : '请使用系统账号登录竞赛管理服务系统';
    app.querySelectorAll('[data-login-tab]').forEach(function (b) {
      b.classList.toggle('active', b.getAttribute('data-login-tab') === tab);
    });
  }
  app.querySelectorAll('[data-login-tab]').forEach(function (b) {
    b.onclick = function () { switchTab(b.getAttribute('data-login-tab')); };
  });

  document.getElementById('login-form').onsubmit = async function (e) {
    e.preventDefault();
    showError('');
    var username = document.getElementById('login-username').value.trim();
    var password = document.getElementById('login-password').value;
    if (!username) { showError('请输入登录账号'); return; }
    if (!password) { showError('请输入登录口令'); return; }
    var btn = document.getElementById('login-submit');
    setBtnLoading(btn, true, '登录中…');
    try {
      var data = await api.post('/api/auth/login', { username: username, password: password });
      saveSession(data.token, data.user);
      try { App.dict = await api.get('/api/system/dict'); } catch (e2) { App.dict = null; }
      toast('登录成功，欢迎 ' + (data.user.realName || data.user.username), 'success');
      try { sessionStorage.removeItem('wx_ai_chat'); } catch (e3) { /* ignore */ }
      if (location.hash === '#/dashboard') handleRoute();
      else location.hash = '#/dashboard';
    } catch (err) {
      showError(err.message || '登录失败，请检查账号与口令');
      document.getElementById('login-password').value = '';
      document.getElementById('login-password').focus();
    } finally {
      setBtnLoading(btn, false);
    }
  };

  document.getElementById('register-form').onsubmit = async function (e) {
    e.preventDefault();
    showError('');
    var d = {
      username: document.getElementById('reg-username').value.trim(),
      realName: document.getElementById('reg-realName').value.trim(),
      password: document.getElementById('reg-password').value,
      college: document.getElementById('reg-college').value,
      studentNo: document.getElementById('reg-studentNo').value.trim(),
      phone: document.getElementById('reg-phone').value.trim(),
      email: document.getElementById('reg-email').value.trim()
    };
    if (!d.username) { showError('请输入登录账号'); return; }
    if (!/^[A-Za-z0-9_]{3,20}$/.test(d.username)) { showError('登录账号需为 3-20 位字母、数字或下划线'); return; }
    if (!d.realName) { showError('请输入真实姓名'); return; }
    if (!/^\S{6,32}$/.test(d.password)) { showError('口令需为 6-32 位，且不能包含空格（如 123456）'); return; }
    if (d.phone && !/^1\d{10}$/.test(d.phone)) { showError('请输入正确的 11 位手机号码'); return; }
    if (d.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(d.email)) { showError('请输入正确的电子邮箱'); return; }
    var btn = document.getElementById('reg-submit');
    setBtnLoading(btn, true, '注册中…');
    try {
      await api.post('/api/auth/register', d);
      toast('注册成功，请使用新账号登录', 'success');
      switchTab('login');
      document.getElementById('login-username').value = d.username;
      document.getElementById('login-password').value = '';
      document.getElementById('login-password').focus();
      document.getElementById('register-form').reset();
    } catch (err) {
      showError(err.message || '注册失败');
    } finally {
      setBtnLoading(btn, false);
    }
  };

  if (mode === 'register') document.getElementById('reg-username').focus();
  else document.getElementById('login-username').focus();
  if (window.Appearance) Appearance.syncUI();
}

/* ---------------- 主框架（侧边导航 + 顶栏 + 内容区） ---------------- */
function renderShell() {
  var u = App.user || { realName: '未登录', role: 'STUDENT' };
  var admin = isAdmin();
  var menus = getMenus();
  var navHtml = '';
  menus.forEach(function (g) {
    navHtml += '<div class="nav-group"><div class="nav-group-title">' + esc(g.group) + '</div>';
    g.items.forEach(function (it) {
      navHtml += '<a class="nav-item" href="#/' + it.key + '" data-nav="' + it.key + '">' +
        icon(it.icon, 17) + '<span>' + esc(it.label) + '</span></a>';
    });
    navHtml += '</div>';
  });
  var roleName = u.roleName || (admin ? '系统管理员' : '学生');
  document.getElementById('app').innerHTML =
    '<div class="layout">' +
      '<aside class="sidebar" id="sidebar">' +
        '<div class="brand">' +
          '<div class="brand-logo">' + icon('trophy', 20) + '</div>' +
          '<div><div class="brand-title">学科竞赛管理服务系统</div><div class="brand-sub">Spring Boot · Spring AI</div></div>' +
        '</div>' +
        '<nav class="nav">' + navHtml + '</nav>' +
        '<div class="sidebar-user">' +
          '<div class="avatar ' + (admin ? 'admin' : 'student') + '">' + esc(initial(u.realName || u.username)) + '</div>' +
          '<div class="grow" style="min-width:0">' +
            '<div class="sidebar-user-name ellipsis">' + esc(u.realName || u.username) + '</div>' +
            '<div class="sidebar-user-role">' + esc(roleName) + (u.college ? ' · ' + esc(u.college) : '') + '</div>' +
          '</div>' +
          '<button type="button" class="sidebar-logout" id="logout-btn" title="退出登录">' + icon('logout', 17) + '</button>' +
        '</div>' +
      '</aside>' +
      '<div class="main">' +
        '<header class="topbar">' +
          '<button type="button" class="menu-toggle" id="menu-toggle" aria-label="展开导航">' + icon('menu', 20) + '</button>' +
          '<div><div class="topbar-title" id="topbar-title">首页看板</div><div class="topbar-crumb" id="topbar-crumb">工作台</div></div>' +
          '<div class="topbar-right">' +
            '<button type="button" class="icon-btn" data-appearance="toggle-theme" title="切换深浅色模式" aria-label="切换深浅色模式">' + icon('moon', 17) + '</button>' +
            '<button type="button" class="icon-btn" data-appearance="open-panel" title="外观与背景设置" aria-label="外观与背景设置">' + icon('palette', 17) + '</button>' +
            '<a class="topbar-ai" href="#/ai">' + icon('sparkles', 15) + '<span>AI 智能助手</span></a>' +
            '<a class="btn btn-sm btn-ghost" href="#/profile" title="个人中心">' + icon('user', 15) + '<span>' + esc(u.realName || u.username) + '</span></a>' +
          '</div>' +
        '</header>' +
        '<main class="content" id="main-content"></main>' +
        '<footer class="footer-bar"><span>© 2026 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统 · 作者：wx</span>' +
          '<span>角色：' + esc(roleName) + ' · 默认口令请及时修改</span></footer>' +
      '</div>' +
    '</div>';

  var toggle = document.getElementById('menu-toggle');
  if (toggle) toggle.onclick = function () { document.getElementById('sidebar').classList.toggle('open'); };
  document.querySelectorAll('.nav-item').forEach(function (a) {
    a.addEventListener('click', function () {
      var sb = document.getElementById('sidebar');
      if (sb) sb.classList.remove('open');
    });
  });
  var logoutBtn = document.getElementById('logout-btn');
  if (logoutBtn) logoutBtn.onclick = async function () {
    var ok = await confirmDialog('确定要退出当前登录账号吗？', { title: '退出登录', okText: '退出登录' });
    if (!ok) return;
    try { await api.post('/api/auth/logout'); } catch (e) { /* 忽略退出异常 */ }
    clearSession();
    try { sessionStorage.removeItem('wx_ai_chat'); } catch (e2) { /* ignore */ }
    toast('已安全退出登录', 'info');
    renderLogin('login');
  };
  if (window.Appearance) Appearance.syncUI();
}

function setActiveNav(key) {
  document.querySelectorAll('.nav-item').forEach(function (a) {
    a.classList.toggle('active', a.getAttribute('data-nav') === key);
  });
  var item = findMenuItem(key);
  var titleEl = document.getElementById('topbar-title');
  var crumbEl = document.getElementById('topbar-crumb');
  if (titleEl) titleEl.textContent = item ? item.label : '首页看板';
  if (crumbEl) {
    var group = '';
    getMenus().forEach(function (g) {
      g.items.forEach(function (it) { if (it.key === key) group = g.group; });
    });
    crumbEl.textContent = (group ? group + ' / ' : '') + (item ? item.label : '首页看板');
  }
  document.title = (item ? item.label + ' - ' : '') + '学科竞赛管理服务系统 · wx';
}

/* ---------------- 路由分发 ---------------- */
var routeSeq = 0;
async function handleRoute() {
  if (!App.token || !App.user) { renderLogin('login'); return; }
  if (!document.getElementById('main-content')) renderShell();
  if (!App.dict) {
    try { App.dict = await api.get('/api/system/dict'); } catch (e) { /* 页面内自行提示 */ }
  }
  var parsed = parseHash();
  var item = findMenuItem(parsed.key);
  if (!item) {
    if (location.hash !== '#/dashboard') { location.hash = '#/dashboard'; return; }
    parsed = { key: 'dashboard', params: {} };
  }
  var seq = ++routeSeq;
  App.route = parsed.key;
  setActiveNav(parsed.key);
  var modalRoot = document.getElementById('modal-root');
  if (modalRoot) modalRoot.innerHTML = '';
  var main = document.getElementById('main-content');
  main.innerHTML = loadingHtml();
  var page = PAGES[parsed.key];
  if (!page) { main.innerHTML = errorHtml('页面暂未实现'); return; }
  try {
    await page.render(main, parsed.params);
  } catch (e) {
    if (seq !== routeSeq) return;
    if (App.token) main.innerHTML = errorHtml(e.message || '页面加载失败，请稍后重试');
  }
}

window.addEventListener('hashchange', handleRoute);

window.addEventListener('DOMContentLoaded', async function () {
  if (App.token && App.user) {
    try { App.dict = await api.get('/api/system/dict'); } catch (e) { /* token 失效时由 request 统一处理 */ }
  }
  if (App.token && App.user) {
    renderShell();
    handleRoute();
  } else {
    renderLogin('login');
  }
});
