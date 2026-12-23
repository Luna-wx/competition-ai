/* ==========================================================================
 * 接口请求层 —— 基于 Spring Boot 与 Spring AI 的学科竞赛管理服务系统
 * 统一封装 token 注入、业务码判断、401 失效处理与文件下载，作者：wx
 * ========================================================================== */
var App = {
  token: localStorage.getItem('wx_token') || '',
  user: (function () {
    try { return JSON.parse(localStorage.getItem('wx_user') || 'null'); } catch (e) { return null; }
  })(),
  dict: null,
  route: ''
};

/* 登录页注册用学院下拉兜底（与后端 BusinessConstants.COLLEGES 保持一致） */
var FALLBACK_COLLEGES = [
  '计算机与人工智能学院', '机械与能源工程学院', '生物与医药学院', '经济与管理学院',
  '艺术与传媒学院', '材料科学与工程学院', '创新创业学院', '基础教学部'
];

/** 对象转查询字符串（忽略空值） */
function qs(params) {
  if (!params) return '';
  var parts = [];
  Object.keys(params).forEach(function (k) {
    var v = params[k];
    if (v === undefined || v === null || v === '') return;
    parts.push(encodeURIComponent(k) + '=' + encodeURIComponent(v));
  });
  return parts.join('&');
}

function saveSession(token, user) {
  App.token = token || '';
  App.user = user || null;
  localStorage.setItem('wx_token', App.token);
  localStorage.setItem('wx_user', JSON.stringify(App.user));
}

function clearSession() {
  App.token = '';
  App.user = null;
  App.dict = null;
  localStorage.removeItem('wx_token');
  localStorage.removeItem('wx_user');
}

/**
 * 底层 HTTP 请求：自动携带 Authorization 头
 * @returns {Promise<any>} 业务 data 字段；非 200 业务码抛出 Error（message 为后端提示）
 */
async function request(method, path, body, opts) {
  opts = opts || {};
  var headers = {};
  if (App.token) headers['Authorization'] = 'Bearer ' + App.token;
  var payload;
  if (body instanceof FormData) {
    payload = body;
  } else if (body !== undefined && body !== null) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  var res;
  try {
    res = await fetch(path, { method: method, headers: headers, body: payload });
  } catch (e) {
    throw new Error('无法连接服务端，请确认系统已启动（默认 http://localhost:8080）');
  }
  if (opts.blob) {
    if (!res.ok) {
      var msg = '文件下载失败';
      try {
        var j = await res.json();
        msg = j.message || msg;
      } catch (e2) { /* ignore */ }
      if (res.status === 401) handleUnauthorized();
      throw new Error(msg);
    }
    return res;
  }
  var data = null;
  try {
    data = await res.json();
  } catch (e3) { /* 非 JSON 响应 */ }
  if (res.status === 401) {
    handleUnauthorized();
    throw new Error((data && data.message) || '登录已失效，请重新登录');
  }
  if (res.status === 403) {
    throw new Error((data && data.message) || '无权限执行该操作');
  }
  if (!data) {
    throw new Error('服务响应异常（HTTP ' + res.status + '）');
  }
  if (data.code !== 200) {
    throw new Error(data.message || '操作失败');
  }
  return data.data;
}

var api = {
  get: function (p) { return request('GET', p); },
  post: function (p, b) { return request('POST', p, b); },
  put: function (p, b) { return request('PUT', p, b); },
  del: function (p) { return request('DELETE', p); },
  upload: function (p, formData) { return request('POST', p, formData); },
  blob: function (p) { return request('GET', p, null, { blob: true }); }
};

/** 401 统一处理：清理会话并回到登录页 */
function handleUnauthorized() {
  if (!App.token && !App.user) return;
  clearSession();
  toast('登录已失效，请重新登录', 'warn');
  if (typeof renderLogin === 'function') renderLogin('login');
}

/**
 * 通过 Authorization 头下载文件（支持 Material 下载、ZIP 导出、CSV 导出）
 * @param {string} path 接口路径（可带查询串）
 * @param {string} fallbackName 兜底文件名
 */
async function downloadFile(path, fallbackName) {
  try {
    var res = await api.blob(path);
    var blob = await res.blob();
    var cd = res.headers.get('Content-Disposition') || '';
    var name = fallbackName || 'download';
    var m = /filename\*?=(?:UTF-8'')?("?)([^";]+)\1/i.exec(cd);
    if (m && m[2]) {
      try { name = decodeURIComponent(m[2]); } catch (e) { name = m[2]; }
    }
    var a = document.createElement('a');
    var url = URL.createObjectURL(blob);
    a.href = url;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    setTimeout(function () {
      URL.revokeObjectURL(url);
      if (a.parentNode) a.parentNode.removeChild(a);
    }, 600);
    toast('已开始下载：' + name, 'success');
  } catch (e) {
    toast(e.message || '下载失败', 'error');
  }
}
