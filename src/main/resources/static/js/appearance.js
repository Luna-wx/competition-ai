/* ==========================================================================
 * 外观设置：浅色 / 深色 / 跟随系统、预设背景、自定义背景图片、遮罩与模糊
 * 作者：wx
 * 说明：所有外观偏好仅保存在浏览器 localStorage（键 wx_appearance），不上传服务器、
 *       不同用户之间互不影响；支持在登录页与登录后顶栏随时切换。
 * ========================================================================== */
(function () {
  var KEY = 'wx_appearance';
  var DEFAULTS = { theme: 'light', bg: 'default', image: '', dim: 35, blur: 0 };

  /* 背景预设：light / dark 分别为浅色与深色模式下的背景，swatch 为选择面板缩略图 */
  var PRESETS = [
    { id: 'default', name: '默认', swatch: 'linear-gradient(135deg, var(--primary-soft), var(--surface) 55%, var(--surface-2))' },
    {
      id: 'dawn', name: '晨曦蓝',
      swatch: 'radial-gradient(240px 140px at 12% 10%, #b9d2ff 0%, transparent 62%), radial-gradient(220px 140px at 88% 8%, #d9c8ff 0%, transparent 58%), linear-gradient(150deg, #eff4ff 0%, #f8faff 52%, #eafaf3 100%)',
      light: 'radial-gradient(1100px 620px at 8% 4%, #b9d2ff 0%, transparent 62%), radial-gradient(980px 620px at 92% 2%, #d9c8ff 0%, transparent 58%), linear-gradient(155deg, #eff4ff 0%, #f8faff 52%, #eafaf3 100%)',
      dark: 'radial-gradient(1100px 620px at 8% 4%, rgba(68, 106, 220, .58) 0%, transparent 62%), radial-gradient(980px 620px at 92% 2%, rgba(118, 78, 212, .46) 0%, transparent 58%), linear-gradient(155deg, #0b1224 0%, #101a33 52%, #0c1f26 100%)'
    },
    {
      id: 'ocean', name: '碧海青',
      swatch: 'radial-gradient(240px 140px at 86% 8%, #b6ecf2 0%, transparent 60%), linear-gradient(150deg, #e3f1ff 0%, #eef8ff 50%, #dff5f2 100%)',
      light: 'radial-gradient(1100px 620px at 86% 6%, #b6ecf2 0%, transparent 60%), linear-gradient(155deg, #e3f1ff 0%, #eef8ff 50%, #dff5f2 100%)',
      dark: 'radial-gradient(1100px 620px at 86% 6%, rgba(26, 146, 170, .46) 0%, transparent 60%), linear-gradient(155deg, #0a1526 0%, #0c1f30 50%, #0a2426 100%)'
    },
    {
      id: 'mint', name: '森屿绿',
      swatch: 'radial-gradient(240px 140px at 12% 10%, #c6efd6 0%, transparent 60%), linear-gradient(150deg, #edf9f0 0%, #f6fcf7 50%, #e2f4ee 100%)',
      light: 'radial-gradient(1100px 620px at 10% 8%, #c6efd6 0%, transparent 60%), linear-gradient(155deg, #edf9f0 0%, #f6fcf7 50%, #e2f4ee 100%)',
      dark: 'radial-gradient(1100px 620px at 10% 8%, rgba(30, 138, 100, .46) 0%, transparent 60%), linear-gradient(155deg, #0a1a16 0%, #0e221e 50%, #0b1f1c 100%)'
    },
    {
      id: 'sunset', name: '暮霞橙',
      swatch: 'radial-gradient(240px 140px at 88% 10%, #ffd9c2 0%, transparent 60%), linear-gradient(150deg, #fff0e4 0%, #fff7f2 50%, #ffe7ea 100%)',
      light: 'radial-gradient(1100px 620px at 88% 8%, #ffd9c2 0%, transparent 60%), linear-gradient(155deg, #fff0e4 0%, #fff7f2 50%, #ffe7ea 100%)',
      dark: 'radial-gradient(1100px 620px at 88% 8%, rgba(196, 92, 62, .46) 0%, transparent 60%), linear-gradient(155deg, #1c1218 0%, #231722 50%, #1b1420 100%)'
    },
    {
      id: 'grid', name: '蓝图网格',
      swatch: 'linear-gradient(rgba(36,86,214,.12) 1px, transparent 1px) 0 0 / 16px 16px, linear-gradient(90deg, rgba(36,86,214,.12) 1px, transparent 1px) 0 0 / 16px 16px, linear-gradient(150deg, #f1f6ff, #e9f0fb)',
      light: 'linear-gradient(rgba(36, 86, 214, .10) 1px, transparent 1px) 0 0 / 26px 26px, linear-gradient(90deg, rgba(36, 86, 214, .10) 1px, transparent 1px) 0 0 / 26px 26px, linear-gradient(155deg, #f1f6ff 0%, #eaf1fb 100%)',
      dark: 'linear-gradient(rgba(111, 149, 255, .13) 1px, transparent 1px) 0 0 / 26px 26px, linear-gradient(90deg, rgba(111, 149, 255, .13) 1px, transparent 1px) 0 0 / 26px 26px, linear-gradient(155deg, #0d1628 0%, #0b1220 100%)'
    }
  ];

  var state = { theme: DEFAULTS.theme, bg: DEFAULTS.bg, image: DEFAULTS.image, dim: DEFAULTS.dim, blur: DEFAULTS.blur };
  var mq = window.matchMedia ? window.matchMedia('(prefers-color-scheme: dark)') : null;
  var panelRefresh = null;

  function cloneDefaults() {
    return { theme: DEFAULTS.theme, bg: DEFAULTS.bg, image: DEFAULTS.image, dim: DEFAULTS.dim, blur: DEFAULTS.blur };
  }

  function load() {
    state = cloneDefaults();
    try {
      var raw = localStorage.getItem(KEY);
      if (raw) {
        var o = JSON.parse(raw);
        if (o && typeof o === 'object') {
          if (o.theme === 'light' || o.theme === 'dark' || o.theme === 'system') state.theme = o.theme;
          if (typeof o.bg === 'string') state.bg = o.bg;
          if (typeof o.image === 'string' && o.image.indexOf('data:image/') === 0) state.image = o.image;
          if (typeof o.dim === 'number' && isFinite(o.dim)) state.dim = Math.max(0, Math.min(85, Math.round(o.dim)));
          if (typeof o.blur === 'number' && isFinite(o.blur)) state.blur = Math.max(0, Math.min(16, Math.round(o.blur)));
        }
      }
    } catch (e) { /* 本地存储不可用或内容异常时使用默认外观 */ }
    if (state.bg === 'custom' && !state.image) state.bg = 'default';
    if (state.bg !== 'default' && state.bg !== 'custom' && !presetById(state.bg)) state.bg = 'default';
  }

  function save() {
    try {
      localStorage.setItem(KEY, JSON.stringify(state));
      return true;
    } catch (e) {
      return false;
    }
  }

  function presetById(id) {
    for (var i = 0; i < PRESETS.length; i++) {
      if (PRESETS[i].id === id) return PRESETS[i];
    }
    return null;
  }

  var sysDark = !!(mq && mq.matches);

  function resolvedTheme() {
    if (state.theme === 'system') return sysDark ? 'dark' : 'light';
    return state.theme === 'dark' ? 'dark' : 'light';
  }

  function ensureBgLayer() {
    var el = document.getElementById('app-bg');
    if (!el) {
      el = document.createElement('div');
      el.id = 'app-bg';
      el.setAttribute('aria-hidden', 'true');
      el.innerHTML = '<div class="bg-img"></div><div class="bg-dim"></div>';
      document.body.appendChild(el);
    }
    return el;
  }

  function apply() {
    var root = document.documentElement;
    var theme = resolvedTheme();
    root.setAttribute('data-theme', theme);
    root.setAttribute('data-theme-pref', state.theme);
    var active = state.bg !== 'default' && (state.bg !== 'custom' || !!state.image);
    root.setAttribute('data-bg', state.bg || 'default');
    root.classList.toggle('has-bg', active);
    var layer = ensureBgLayer();
    var img = layer.querySelector('.bg-img');
    var dim = layer.querySelector('.bg-dim');
    if (active) {
      img.style.background = '';
      img.style.backgroundImage = '';
      if (state.bg === 'custom') {
        img.style.backgroundImage = 'url("' + state.image + '")';
        img.style.backgroundSize = 'cover';
        img.style.backgroundPosition = 'center';
        img.style.backgroundRepeat = 'no-repeat';
      } else {
        var p = presetById(state.bg);
        if (p) img.style.background = (theme === 'dark' ? p.dark : p.light) || '';
      }
      img.style.filter = state.blur > 0 ? 'blur(' + state.blur + 'px)' : 'none';
      dim.style.background = theme === 'dark'
        ? 'rgba(7, 11, 20, ' + (state.dim / 100) + ')'
        : 'rgba(245, 247, 251, ' + (state.dim / 100) + ')';
    } else {
      img.style.background = '';
      img.style.backgroundImage = '';
      img.style.filter = '';
      dim.style.background = '';
    }
    syncUI();
  }

  function syncUI() {
    var dark = resolvedTheme() === 'dark';
    var btns = document.querySelectorAll('[data-appearance="toggle-theme"]');
    for (var i = 0; i < btns.length; i++) {
      var b = btns[i];
      if (typeof icon === 'function') b.innerHTML = icon(dark ? 'sun' : 'moon', 17);
      b.title = dark ? '切换到浅色模式' : '切换到深色模式';
      b.setAttribute('aria-label', b.title);
    }
  }

  function toggleTheme() {
    state.theme = resolvedTheme() === 'dark' ? 'light' : 'dark';
    apply();
    save();
    if (panelRefresh) panelRefresh();
  }

  /* ---------------- 外观设置面板 ---------------- */
  function panelHtml() {
    var html = '<div class="apn">' +
      '<div class="apn-section">' +
        '<div class="apn-title">主题模式<span class="muted small" style="font-weight:400">即时生效，自动记住选择</span></div>' +
        '<div class="apn-seg" role="group" aria-label="主题模式">' +
          '<button type="button" data-apn-theme="light">' + icon('sun', 14) + '浅色</button>' +
          '<button type="button" data-apn-theme="dark">' + icon('moon', 14) + '深色</button>' +
          '<button type="button" data-apn-theme="system">' + icon('dashboard', 14) + '跟随系统</button>' +
        '</div>' +
      '</div>' +
      '<div class="apn-section">' +
        '<div class="apn-title">背景主题<span class="muted small" style="font-weight:400">深色模式下预设会自动切换为对应深色背景</span></div>' +
        '<div class="bg-grid">' +
          PRESETS.map(function (p) {
            return '<button type="button" class="bg-tile" data-apn-bg="' + p.id + '" style="background:' + p.swatch + ';background-size:cover" title="' + esc(p.name) + '">' +
              '<span>' + esc(p.name) + '</span><i class="bg-check">' + icon('check', 11) + '</i></button>';
          }).join('') +
          '<button type="button" class="bg-tile" data-apn-bg="custom" id="apn-custom-tile" title="上传本地图片作为背景">' +
            '<i class="bg-upload-ic">' + icon('image', 20) + '</i><span>我的图片</span>' +
          '</button>' +
        '</div>' +
        '<div class="apn-row" style="margin-top:12px">' +
          '<button type="button" class="btn btn-sm btn-soft" id="apn-upload">' + icon('upload', 14) + '上传本地图片</button>' +
          '<button type="button" class="btn btn-sm" id="apn-remove">' + icon('trash', 14) + '移除自定义图片</button>' +
          '<input type="file" id="apn-file" accept="image/*" style="display:none">' +
          '<span class="muted small" id="apn-file-tip">支持 jpg / png / webp，图片自动压缩，仅保存在本机浏览器</span>' +
        '</div>' +
      '</div>' +
      '<div class="apn-section">' +
        '<div class="apn-title">背景效果<span class="muted small" style="font-weight:400">仅在选择预设或自定义图片后生效</span></div>' +
        '<div class="apn-range"><label>遮罩浓度</label><input type="range" id="apn-dim" min="0" max="85" step="5" value="' + state.dim + '"><b id="apn-dim-val">' + state.dim + '%</b></div>' +
        '<div class="apn-range"><label>背景模糊</label><input type="range" id="apn-blur" min="0" max="16" step="1" value="' + state.blur + '"><b id="apn-blur-val">' + state.blur + 'px</b></div>' +
        '<div class="apn-hint">遮罩用于压暗或淡化背景，保证文字清晰；建议深色模式配合 30%–55% 遮罩，自定义照片可从 30% 起微调。</div>' +
      '</div>' +
    '</div>';
    return html;
  }

  function compressImage(img, maxSide, quality) {
    var w = img.naturalWidth || img.width;
    var h = img.naturalHeight || img.height;
    var scale = Math.min(1, maxSide / Math.max(w, h));
    var cw = Math.max(1, Math.round(w * scale));
    var ch = Math.max(1, Math.round(h * scale));
    var canvas = document.createElement('canvas');
    canvas.width = cw;
    canvas.height = ch;
    var ctx = canvas.getContext('2d');
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, cw, ch);
    ctx.drawImage(img, 0, 0, cw, ch);
    return canvas.toDataURL('image/jpeg', quality);
  }

  function refreshPanel(modal) {
    if (!modal) return;
    var i;
    var themeBtns = modal.querySelectorAll('[data-apn-theme]');
    for (i = 0; i < themeBtns.length; i++) themeBtns[i].classList.toggle('active', themeBtns[i].getAttribute('data-apn-theme') === state.theme);
    var bgBtns = modal.querySelectorAll('[data-apn-bg]');
    for (i = 0; i < bgBtns.length; i++) bgBtns[i].classList.toggle('active', bgBtns[i].getAttribute('data-apn-bg') === state.bg);
    var tile = modal.querySelector('#apn-custom-tile');
    if (tile) {
      var label = tile.querySelector('span');
      var ic = tile.querySelector('.bg-upload-ic');
      if (state.image) {
        tile.classList.add('has-img');
        tile.style.backgroundImage = 'url("' + state.image + '")';
        tile.style.backgroundSize = 'cover';
        tile.style.backgroundPosition = 'center';
        if (label) label.textContent = '我的图片';
        if (ic) ic.style.display = 'none';
      } else {
        tile.classList.remove('has-img');
        tile.style.backgroundImage = '';
        if (label) label.textContent = '上传图片';
        if (ic) ic.style.display = '';
      }
    }
    var removeBtn = modal.querySelector('#apn-remove');
    if (removeBtn) removeBtn.classList.toggle('hidden', !state.image);
    var dimIn = modal.querySelector('#apn-dim'), blurIn = modal.querySelector('#apn-blur');
    var dimVal = modal.querySelector('#apn-dim-val'), blurVal = modal.querySelector('#apn-blur-val');
    if (dimIn) dimIn.value = state.dim;
    if (blurIn) blurIn.value = state.blur;
    if (dimVal) dimVal.textContent = state.dim + '%';
    if (blurVal) blurVal.textContent = state.blur + 'px';
  }

  function openPanel() {
    if (typeof showModal !== 'function') return;
    var modalEl = null;
    showModal({
      title: '外观与背景设置',
      width: 'lg',
      html: panelHtml(),
      footer: '<button type="button" class="btn btn-soft" id="apn-reset">恢复默认</button><button type="button" class="btn btn-primary" data-modal-close>完成</button>',
      onMount: function (modal) {
        modalEl = modal;
        function refresh() { refreshPanel(modal); }
        panelRefresh = refresh;
        refresh();

        var themeBtns = modal.querySelectorAll('[data-apn-theme]');
        for (var i = 0; i < themeBtns.length; i++) {
          themeBtns[i].onclick = function () {
            state.theme = this.getAttribute('data-apn-theme');
            apply();
            save();
            refresh();
          };
        }

        var fileIn = modal.querySelector('#apn-file');
        function upload(file) {
          if (!file) return;
          if (!/^image\//.test(file.type)) { toast('请选择图片文件（jpg / png / webp 等）', 'error'); return; }
          if (file.size > 12 * 1024 * 1024) { toast('图片过大，请选择 12MB 以内的图片', 'error'); return; }
          var reader = new FileReader();
          reader.onerror = function () { toast('图片读取失败，请更换图片', 'error'); };
          reader.onload = function () {
            var img = new Image();
            img.onerror = function () { toast('图片解析失败，请更换图片', 'error'); };
            img.onload = function () {
              var dataUrl = compressImage(img, 1920, 0.82);
              state.image = dataUrl;
              state.bg = 'custom';
              if (!save()) {
                dataUrl = compressImage(img, 1280, 0.72);
                state.image = dataUrl;
                if (!save()) {
                  state.image = '';
                  state.bg = 'default';
                  apply();
                  refresh();
                  toast('图片体积过大，无法保存到浏览器本地，请换一张小图', 'error');
                  return;
                }
              }
              apply();
              refresh();
              toast('背景图片已更新', 'success');
            };
            img.src = reader.result;
          };
          reader.readAsDataURL(file);
        }

        var uploadBtn = modal.querySelector('#apn-upload');
        if (uploadBtn) uploadBtn.onclick = function () { fileIn.click(); };
        fileIn.onchange = function () {
          upload(fileIn.files && fileIn.files[0]);
          fileIn.value = '';
        };

        var removeBtn = modal.querySelector('#apn-remove');
        if (removeBtn) removeBtn.onclick = function () {
          state.image = '';
          if (state.bg === 'custom') state.bg = 'default';
          apply();
          save();
          refresh();
          toast('已移除自定义背景图片', 'info');
        };

        var bgBtns = modal.querySelectorAll('[data-apn-bg]');
        for (var j = 0; j < bgBtns.length; j++) {
          bgBtns[j].onclick = function () {
            var id = this.getAttribute('data-apn-bg');
            if (id === 'custom' && !state.image) { fileIn.click(); return; }
            state.bg = id;
            apply();
            save();
            refresh();
          };
        }

        var dimIn = modal.querySelector('#apn-dim'), blurIn = modal.querySelector('#apn-blur');
        dimIn.oninput = function () {
          state.dim = Number(this.value) || 0;
          modal.querySelector('#apn-dim-val').textContent = state.dim + '%';
          apply();
        };
        dimIn.onchange = function () { save(); };
        blurIn.oninput = function () {
          state.blur = Number(this.value) || 0;
          modal.querySelector('#apn-blur-val').textContent = state.blur + 'px';
          apply();
        };
        blurIn.onchange = function () { save(); };

        var resetBtn = modal.querySelector('#apn-reset');
        if (resetBtn) resetBtn.onclick = function () {
          state = cloneDefaults();
          apply();
          save();
          refresh();
          toast('已恢复默认外观', 'success');
        };
      },
      onClose: function () { panelRefresh = null; }
    });
  }

  window.Appearance = {
    apply: apply,
    syncUI: syncUI,
    toggleTheme: toggleTheme,
    openPanel: openPanel,
    getState: function () {
      return { theme: state.theme, resolved: resolvedTheme(), bg: state.bg, hasImage: !!state.image, imageSize: state.image.length, dim: state.dim, blur: state.blur };
    }
  };

  function bindGlobal() {
    document.addEventListener('click', function (e) {
      var t = e.target && e.target.closest ? e.target.closest('[data-appearance]') : null;
      if (!t) return;
      var act = t.getAttribute('data-appearance');
      if (act === 'toggle-theme') { e.preventDefault(); toggleTheme(); }
      else if (act === 'open-panel') { e.preventDefault(); openPanel(); }
    });
    if (mq && mq.addEventListener) {
      mq.addEventListener('change', function () {
        sysDark = !!mq.matches;
        if (state.theme === 'system') apply();
      });
    }
  }

  function init() {
    load();
    apply();
    bindGlobal();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
