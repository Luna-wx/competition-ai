/* ==========================================================================
 * 通用 UI 组件与工具 —— 作者：wx
 * 图标、提示、弹窗、分页、图表（纯 CSS/SVG，无外部依赖）与 Markdown 渲染
 * ========================================================================== */
var ICON_PATHS = {
  dashboard: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
  trophy: '<path d="M8 4h8v5a4 4 0 0 1-8 0V4z"/><path d="M8 6H5a2 2 0 0 0 2 4h1"/><path d="M16 6h3a2 2 0 0 1-2 4h-1"/><path d="M12 13v4"/><path d="M8 20h8"/><path d="M10 16h4v4h-4z"/>',
  users: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/>',
  user: '<path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>',
  upload: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/>',
  download: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" y1="15" x2="12" y2="3"/>',
  folder: '<path d="M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z"/>',
  file: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/>',
  check: '<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><polyline points="9 12 11 14 15 10"/>',
  expert: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><polyline points="16 11 18 13 22 9"/>',
  star: '<polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>',
  award: '<circle cx="12" cy="8" r="6"/><path d="M15.477 12.89 17 22l-5-3-5 3 1.523-9.11"/>',
  chart: '<line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/><line x1="2" y1="20" x2="22" y2="20"/>',
  activity: '<polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>',
  robot: '<rect x="4" y="8" width="16" height="12" rx="3"/><path d="M12 8V4"/><circle cx="12" cy="3" r="1"/><circle cx="9" cy="13" r="1.2"/><circle cx="15" cy="13" r="1.2"/><path d="M9 17h6"/>',
  sparkles: '<path d="M12 3l1.9 4.6L18.5 9.5l-4.6 1.9L12 16l-1.9-4.6L5.5 9.5l4.6-1.9z"/><path d="M19 15l.9 2.1 2.1.9-2.1.9L19 21l-.9-2.1-2.1-.9 2.1-.9z"/>',
  settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/>',
  search: '<circle cx="11" cy="11" r="7"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>',
  plus: '<line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>',
  refresh: '<polyline points="23 4 23 10 17 10"/><polyline points="1 20 1 14 7 14"/><path d="M3.51 9a9 9 0 0 1 14.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0 0 20.49 15"/>',
  lock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  unlock: '<rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 9.9-1"/>',
  clock: '<circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>',
  alert: '<path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>',
  trash: '<polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/><path d="M10 11v6M14 11v6"/><path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>',
  edit: '<path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4z"/>',
  eye: '<path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/>',
  send: '<line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>',
  menu: '<line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/>',
  copy: '<rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>',
  building: '<rect x="4" y="2" width="16" height="20" rx="2"/><line x1="9" y1="7" x2="9" y2="7.01"/><line x1="15" y1="7" x2="15" y2="7.01"/><line x1="9" y1="11" x2="9" y2="11.01"/><line x1="15" y1="11" x2="15" y2="11.01"/><path d="M9 20v-4h6v4"/>',
  book: '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>',
  key: '<path d="M21 2l-2 2m-7.61 7.61a5.5 5.5 0 1 1-7.778 7.778 5.5 5.5 0 0 1 7.777-7.777zm0 0L15.5 7.5m0 0l3 3L22 7l-3-3m-3.5 3.5L19 4"/>',
  info: '<circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/>',
  trend: '<polyline points="23 6 13.5 15.5 8.5 10.5 1 18"/><polyline points="17 6 23 6 23 12"/>',
  layers: '<polygon points="12 2 2 7 12 12 22 7 12 2"/><polyline points="2 17 12 22 22 17"/><polyline points="2 12 12 17 22 12"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>',
  moon: '<path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>',
  palette: '<path d="M12 2a10 10 0 1 0 0 20c1.1 0 2-.9 2-2 0-.6-.2-1.1-.6-1.4-.4-.4-.6-.8-.6-1.4 0-1.1.9-2 2-2h2.4A4.8 4.8 0 0 0 22 10.4C22 5.8 17.5 2 12 2z"/><circle cx="7.5" cy="10.5" r="1"/><circle cx="10.5" cy="6.5" r="1"/><circle cx="15" cy="7.5" r="1"/><circle cx="17.5" cy="12" r="1"/>',
  image: '<rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><path d="M21 15l-5-5L5 21"/>'
};

function icon(name, size) {
  var p = ICON_PATHS[name] || ICON_PATHS.info;
  var s = size || 18;
  return '<svg width="' + s + '" height="' + s + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">' + p + '</svg>';
}

/** HTML 转义，所有后端文本渲染前必须调用 */
function esc(v) {
  if (v === null || v === undefined) return '';
  return String(v).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

/** 时间格式化：yyyy-MM-dd HH:mm */
function fmt(v) {
  if (!v) return '—';
  var s = String(v).replace('T', ' ');
  return s.length >= 16 ? s.slice(0, 16) : s;
}
function fmtDate(v) {
  if (!v) return '—';
  return String(v).slice(0, 10);
}
function toInputTime(v) {
  if (!v) return '';
  var s = String(v).replace(' ', 'T');
  return s.length >= 16 ? s.slice(0, 16) : s;
}
function money(v) {
  var n = Number(v || 0);
  return (Math.round(n * 100) / 100).toFixed(2);
}
function fileSize(n) {
  n = Number(n || 0);
  if (n < 1024) return n + ' B';
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB';
  return (n / 1024 / 1024).toFixed(2) + ' MB';
}
function initial(name) {
  var s = String(name || '?').trim();
  return s ? s.slice(0, 1).toUpperCase() : '?';
}

/** 状态 -> 徽标颜色 */
function badgeClass(s) {
  s = String(s || '');
  if (/一等奖/.test(s)) return 'purple';
  if (/二等奖/.test(s)) return '';
  if (/三等奖/.test(s)) return 'cyan';
  if (/^(报名中|审查通过|已提交|已审核|通过|获奖|已核验|已落地|已签约|可用|已接受|已受理|已评审|已公示)$/.test(s)) return 'green';
  if (/^(已满|待审查|已指派|待处理|待对接|需补正|需复核|需人工复核|筹备中|已登记|审查退回|退回补正|回避中|洽谈中|草稿)$/.test(s)) return 'amber';
  if (/^(审查不通过|不通过|高度疑似重复|已退回|已驳回|停用|已作废|已终止|无权限)$/.test(s)) return 'red';
  if (/^(评审中|未启动|进行中)$/.test(s)) return 'purple';
  if (/^(已结束|未获奖|未发现重复)$/.test(s)) return 'gray';
  return '';
}
function badge(text) {
  if (text === null || text === undefined || text === '') return '<span class="muted">—</span>';
  return '<span class="badge ' + badgeClass(text) + '">' + esc(text) + '</span>';
}

/* ---------------- Toast 提示 ---------------- */
function toast(msg, type) {
  type = type || 'success';
  var root = document.getElementById('toast-root');
  if (!root) return;
  var icons = { success: '✓', error: '✕', info: 'i', warn: '!' };
  var div = document.createElement('div');
  div.className = 'toast toast-' + type;
  div.innerHTML = '<span class="toast-ic">' + (icons[type] || 'i') + '</span><span class="toast-msg">' + esc(msg) + '</span>';
  root.appendChild(div);
  setTimeout(function () {
    div.classList.add('toast-out');
    setTimeout(function () { if (div.parentNode) div.parentNode.removeChild(div); }, 280);
  }, type === 'error' ? 4200 : 2800);
}

/* ---------------- 弹窗 ---------------- */
/**
 * 打开弹窗
 * @param {Object} opt {title, html, width: 'sm'|'md'|'lg'|'xl', footer, onMount(modal, close), onClose}
 * @returns {Function} close
 */
function showModal(opt) {
  var root = document.getElementById('modal-root');
  var wrap = document.createElement('div');
  wrap.className = 'modal-mask';
  var widthCls = opt.width && opt.width !== 'md' ? ' modal-' + opt.width : '';
  wrap.innerHTML = '<div class="modal' + widthCls + '" role="dialog" aria-modal="true">' +
    '<div class="modal-hd"><h3>' + esc(opt.title || '') + '</h3><button type="button" class="modal-x" data-modal-close aria-label="关闭">×</button></div>' +
    '<div class="modal-bd">' + (opt.html || '') + '</div>' +
    (opt.footer ? '<div class="modal-ft">' + opt.footer + '</div>' : '') +
    '</div>';
  root.appendChild(wrap);
  var closed = false;
  function onKey(e) {
    if (e.key === 'Escape') close();
  }
  function close() {
    if (closed) return;
    closed = true;
    document.removeEventListener('keydown', onKey);
    if (wrap.parentNode) wrap.parentNode.removeChild(wrap);
    if (typeof opt.onClose === 'function') opt.onClose();
  }
  wrap.addEventListener('click', function (e) {
    if (e.target === wrap) close();
    if (e.target.closest && e.target.closest('[data-modal-close]')) close();
  });
  document.addEventListener('keydown', onKey);
  if (typeof opt.onMount === 'function') {
    opt.onMount(wrap.querySelector('.modal'), close);
  }
  return close;
}

/** 二次确认弹窗，返回 Promise<boolean> */
function confirmDialog(message, opt) {
  opt = opt || {};
  return new Promise(function (resolve) {
    var done = false;
    function finish(v) {
      if (done) return;
      done = true;
      resolve(v);
    }
    var close = showModal({
      title: opt.title || '操作确认',
      width: 'sm',
      html: '<div class="confirm-text">' + esc(message) + '</div>',
      footer: '<button type="button" class="btn" data-act="cancel">取消</button>' +
        '<button type="button" class="btn ' + (opt.danger ? 'btn-danger' : 'btn-primary') + '" data-act="ok">' + esc(opt.okText || '确认') + '</button>',
      onClose: function () { finish(false); },
      onMount: function (modal) {
        modal.querySelector('[data-act="cancel"]').onclick = function () { finish(false); close(); };
        modal.querySelector('[data-act="ok"]').onclick = function () { finish(true); close(); };
      }
    });
  });
}

/* ---------------- 常用片段 ---------------- */
function loadingHtml(text) {
  return '<div class="loading-box"><div class="spinner"></div><span>' + esc(text || '数据加载中，请稍候…') + '</span></div>';
}
function emptyHtml(text) {
  return '<div class="empty">' + icon('folder', 40) + '<div>' + esc(text || '暂无数据') + '</div></div>';
}
function errorHtml(msg, retryId) {
  return '<div class="error-box"><p>' + esc(msg || '加载失败') + '</p>' +
    (retryId ? '<button type="button" class="btn btn-sm" id="' + retryId + '">重新加载</button>' : '') + '</div>';
}
function statCard(label, value, iconName, color, hint) {
  return '<div class="stat-card">' +
    '<div class="stat-ic ' + (color || '') + '">' + icon(iconName || 'chart', 20) + '</div>' +
    '<div><div class="stat-val">' + esc(value) + '</div><div class="stat-label">' + esc(label) + '</div>' +
    (hint ? '<div class="stat-hint">' + esc(hint) + '</div>' : '') + '</div></div>';
}

/* ---------------- 纯 CSS 图表 ---------------- */
function barList(items, color, opt) {
  opt = opt || {};
  items = items || [];
  if (!items.length) return emptyHtml('暂无统计数据');
  var max = 0;
  items.forEach(function (it) { max = Math.max(max, Number(it.value) || 0); });
  var html = '<div class="chart-list">';
  items.forEach(function (it) {
    var v = Number(it.value) || 0;
    var pct = max > 0 ? Math.max(v > 0 ? 3 : 0, Math.round(v / max * 100)) : 0;
    html += '<div class="bar-row"><div class="bar-label" title="' + esc(it.name) + '">' + esc(it.name) + '</div>' +
      '<div class="bar-track"><div class="bar-fill ' + (color || '') + '" style="width:' + pct + '%"></div></div>' +
      '<div class="bar-val">' + v + '</div></div>';
  });
  html += '</div>';
  return html;
}

var DONUT_COLORS = ['var(--chart-1)', 'var(--chart-2)', 'var(--chart-3)', 'var(--chart-4)', 'var(--chart-5)', 'var(--chart-6)', 'var(--chart-7)'];

function donut(items, colors) {
  items = items || [];
  colors = colors || DONUT_COLORS;
  var total = 0;
  items.forEach(function (it) { total += Number(it.value) || 0; });
  var segs = [], acc = 0, legend = '';
  if (total <= 0) {
    segs.push('var(--chart-empty) 0% 100%');
  } else {
    items.forEach(function (it, idx) {
      var v = Number(it.value) || 0;
      if (v <= 0) return;
      var start = acc / total * 100;
      acc += v;
      var end = acc / total * 100;
      segs.push(colors[idx % colors.length] + ' ' + start.toFixed(2) + '% ' + end.toFixed(2) + '%');
    });
  }
  items.forEach(function (it, idx) {
    var v = Number(it.value) || 0;
    var pct = total > 0 ? Math.round(v / total * 1000) / 10 : 0;
    legend += '<div class="legend-item"><span class="legend-dot" style="background:' + colors[idx % colors.length] + '"></span>' +
      '<span>' + esc(it.name) + '</span><b>' + v + ' · ' + pct + '%</b></div>';
  });
  return '<div class="donut-wrap"><div class="donut" style="background:conic-gradient(' + segs.join(',') + ')">' +
    '<div class="donut-center">' + total + '<small>合计</small></div></div>' +
    '<div class="legend grow">' + legend + '</div></div>';
}

/* ---------------- 分页 ---------------- */
function pagerHtml(pd, unit) {
  if (!pd) return '';
  var cur = Number(pd.current) || 1;
  var pages = Number(pd.pages) || 0;
  var total = Number(pd.total) || 0;
  var html = '<div class="pager"><div>共 <b>' + total + '</b> 条' + (unit ? ' ' + esc(unit) : '') +
    ' · 第 ' + cur + ' / ' + Math.max(pages, 1) + ' 页</div><div class="pager-btns">';
  html += '<button type="button" data-page="' + (cur - 1) + '"' + (cur <= 1 ? ' disabled' : '') + '>上一页</button>';
  var start = Math.max(1, cur - 2), end = Math.min(pages, cur + 2);
  if (start > 1) {
    html += '<button type="button" data-page="1">1</button>';
    if (start > 2) html += '<span class="muted">…</span>';
  }
  for (var i = start; i <= end; i++) {
    html += '<button type="button" data-page="' + i + '"' + (i === cur ? ' class="active"' : '') + '>' + i + '</button>';
  }
  if (end < pages) {
    if (end < pages - 1) html += '<span class="muted">…</span>';
    html += '<button type="button" data-page="' + pages + '">' + pages + '</button>';
  }
  html += '<button type="button" data-page="' + (cur + 1) + '"' + (cur >= pages ? ' disabled' : '') + '>下一页</button>';
  html += '</div></div>';
  return html;
}

function bindPager(root, pd, goFn) {
  if (!pd) return;
  root.querySelectorAll('.pager-btns button[data-page]').forEach(function (btn) {
    btn.onclick = function () {
      if (btn.disabled) return;
      var p = Number(btn.getAttribute('data-page'));
      if (p >= 1 && p <= Math.max(1, Number(pd.pages) || 1)) goFn(p);
    };
  });
}

/* ---------------- 表单辅助 ---------------- */
function field(label, control, opt) {
  opt = opt || {};
  return '<div class="field' + (opt.full ? ' full' : '') + '"><label>' + esc(label) +
    (opt.req ? '<span class="req">*</span>' : '') + '</label>' + control +
    (opt.hint ? '<div class="hint">' + opt.hint + '</div>' : '') + '</div>';
}
function inputHtml(id, name, value, opt) {
  opt = opt || {};
  return '<input class="input" id="' + id + '" name="' + name + '" type="' + (opt.type || 'text') + '"' +
    (opt.placeholder ? ' placeholder="' + esc(opt.placeholder) + '"' : '') +
    (opt.value !== undefined && opt.value !== null && value !== undefined && value !== null ? ' value="' + esc(value) + '"' : (value !== undefined && value !== null ? ' value="' + esc(value) + '"' : '')) +
    (opt.min !== undefined ? ' min="' + opt.min + '"' : '') + (opt.max !== undefined ? ' max="' + opt.max + '"' : '') +
    (opt.step !== undefined ? ' step="' + opt.step + '"' : '') + (opt.required ? ' required' : '') +
    (opt.disabled ? ' disabled' : '') + (opt.readonly ? ' readonly' : '') + '>';
}
function selectHtml(id, name, options, value, opt) {
  opt = opt || {};
  var html = '<select class="select" id="' + id + '" name="' + name + '"' + (opt.required ? ' required' : '') + (opt.disabled ? ' disabled' : '') + '>';
  if (opt.placeholder !== undefined) html += '<option value="">' + esc(opt.placeholder) + '</option>';
  (options || []).forEach(function (o) {
    var v = typeof o === 'object' ? o.value : o;
    var t = typeof o === 'object' ? o.label : o;
    html += '<option value="' + esc(v) + '"' + (String(value === undefined || value === null ? '' : value) === String(v) ? ' selected' : '') + '>' + esc(t) + '</option>';
  });
  html += '</select>';
  return html;
}
function textareaHtml(id, name, value, opt) {
  opt = opt || {};
  return '<textarea class="textarea" id="' + id + '" name="' + name + '" rows="' + (opt.rows || 4) + '"' +
    (opt.placeholder ? ' placeholder="' + esc(opt.placeholder) + '"' : '') +
    (opt.maxlength ? ' maxlength="' + opt.maxlength + '"' : '') + '>' + esc(value || '') + '</textarea>';
}
/** 收集表单字段：input[type=number] 自动转数字，checkbox 转 1/0，空串转 null */
function formValues(form) {
  var data = {};
  form.querySelectorAll('[name]').forEach(function (el) {
    var name = el.getAttribute('name');
    if (el.type === 'checkbox') {
      data[name] = el.checked ? 1 : 0;
    } else if (el.type === 'number' || el.getAttribute('data-num') === '1') {
      data[name] = el.value === '' ? null : Number(el.value);
    } else {
      var v = el.value;
      data[name] = typeof v === 'string' && v.trim() === '' ? null : (typeof v === 'string' ? v.trim() : v);
    }
  });
  return data;
}
function setBtnLoading(btn, loading, text) {
  if (!btn) return;
  if (loading) {
    btn.dataset.oldText = btn.innerHTML;
    btn.classList.add('is-loading');
    btn.innerHTML = '<span class="spinner" style="width:14px;height:14px;border-width:2px"></span>' + esc(text || '处理中…');
  } else {
    btn.classList.remove('is-loading');
    if (btn.dataset.oldText) btn.innerHTML = btn.dataset.oldText;
  }
}
/** 调用接口并统一提示成功/失败；成功返回 data，失败返回 undefined */
async function submitAction(btn, fn, okMsg) {
  if (btn && btn.classList.contains('is-loading')) return undefined;
  setBtnLoading(btn, true, '提交中…');
  try {
    var data = await fn();
    if (okMsg) toast(okMsg, 'success');
    return data === undefined ? true : data;
  } catch (e) {
    toast(e.message || '操作失败', 'error');
    return undefined;
  } finally {
    setBtnLoading(btn, false);
  }
}

function copyText(text) {
  var finish = function (ok) {
    if (ok) toast('已复制到剪贴板', 'success');
    else toast('复制失败，请手动选择文本复制', 'warn');
  };
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(text).then(function () { finish(true); }, function () { fallbackCopy(text, finish); });
  } else {
    fallbackCopy(text, finish);
  }
}
function fallbackCopy(text, cb) {
  try {
    var ta = document.createElement('textarea');
    ta.value = text;
    ta.style.position = 'fixed';
    ta.style.left = '-9999px';
    document.body.appendChild(ta);
    ta.select();
    var ok = document.execCommand('copy');
    document.body.removeChild(ta);
    cb(ok);
  } catch (e) { cb(false); }
}

/* ---------------- Markdown 轻量渲染（AI 回答展示） ---------------- */
function splitRow(line) {
  return line.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map(function (c) { return c.trim(); });
}
function md(text) {
  if (!text) return '';
  var src = String(text).replace(/\r\n?/g, '\n');
  var codeBlocks = [];
  src = src.replace(/```[\w-]*\n([\s\S]*?)```/g, function (m, code) {
    codeBlocks.push(code);
    return '\n@@CODE' + (codeBlocks.length - 1) + '@@\n';
  });
  function inline(s) {
    s = esc(s);
    s = s.replace(/`([^`]+)`/g, '<code>$1</code>');
    s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
    s = s.replace(/~~([^~]+)~~/g, '<del>$1</del>');
    return s;
  }
  var lines = src.split('\n'), out = [], i = 0;
  while (i < lines.length) {
    var line = lines[i];
    if (/^\s*$/.test(line)) { i++; continue; }
    var cm = /^@@CODE(\d+)@@$/.exec(line.trim());
    if (cm) {
      out.push('<pre><code>' + esc(codeBlocks[Number(cm[1])].replace(/\n$/, '')) + '</code></pre>');
      i++; continue;
    }
    var hm = /^(#{1,5})\s+(.*)$/.exec(line);
    if (hm) {
      var lv = Math.min(hm[1].length + 2, 6);
      out.push('<h' + lv + '>' + inline(hm[2]) + '</h' + lv + '>');
      i++; continue;
    }
    if (/^---+$/.test(line.trim())) { out.push('<hr>'); i++; continue; }
    if (/^\s*\|.*\|\s*$/.test(line) && i + 1 < lines.length && /^\s*\|[\s:|-]+\|\s*$/.test(lines[i + 1])) {
      var head = splitRow(line);
      i += 2;
      var rows = [];
      while (i < lines.length && /^\s*\|.*\|\s*$/.test(lines[i])) { rows.push(splitRow(lines[i])); i++; }
      var t = '<table><thead><tr>' + head.map(function (c) { return '<th>' + inline(c) + '</th>'; }).join('') + '</tr></thead><tbody>';
      rows.forEach(function (r) {
        t += '<tr>' + r.map(function (c) { return '<td>' + inline(c) + '</td>'; }).join('') + '</tr>';
      });
      t += '</tbody></table>';
      out.push(t); continue;
    }
    if (/^\s*>\s?/.test(line)) {
      var q = [];
      while (i < lines.length && /^\s*>\s?/.test(lines[i])) { q.push(inline(lines[i].replace(/^\s*>\s?/, ''))); i++; }
      out.push('<blockquote>' + q.join('<br>') + '</blockquote>'); continue;
    }
    if (/^\s*[-*+]\s+/.test(line)) {
      var ul = [];
      while (i < lines.length && /^\s*[-*+]\s+/.test(lines[i])) { ul.push('<li>' + inline(lines[i].replace(/^\s*[-*+]\s+/, '')) + '</li>'); i++; }
      out.push('<ul>' + ul.join('') + '</ul>'); continue;
    }
    if (/^\s*\d+[.、)]\s+/.test(line)) {
      var ol = [];
      while (i < lines.length && /^\s*\d+[.、)]\s+/.test(lines[i])) { ol.push('<li>' + inline(lines[i].replace(/^\s*\d+[.、)]\s+/, '')) + '</li>'); i++; }
      out.push('<ol>' + ol.join('') + '</ol>'); continue;
    }
    var p = [];
    while (i < lines.length && !/^\s*$/.test(lines[i]) && !/^(#{1,5})\s+/.test(lines[i]) &&
      !/^\s*[-*+]\s+/.test(lines[i]) && !/^\s*\d+[.、)]\s+/.test(lines[i]) && !/^\s*>/.test(lines[i]) &&
      !/^@@CODE/.test(lines[i].trim()) && !/^\s*\|.*\|\s*$/.test(lines[i])) {
      p.push(inline(lines[i]));
      i++;
    }
    if (p.length) out.push('<p>' + p.join('<br>') + '</p>');
    else i++;
  }
  return '<div class="md">' + out.join('') + '</div>';
}
