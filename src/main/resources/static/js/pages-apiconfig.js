/* ==========================================================================
 * 用户配置中心：自助配置大模型 API、选择收费形式、查看用量与计费流水
 * 作者：wx
 * ========================================================================== */
PAGES.apiconfig = {
  render: async function (main) {
    var BILLING_ORDER = ['FREE', 'BYOK', 'PREPAID', 'PAY_PER_USE'];
    var CHAT_TYPES = [
      { value: 'qa', label: '智能问答' },
      { value: 'polish', label: '通知润色' },
      { value: 'proposal', label: '申报书建议' },
      { value: 'roadshow', label: '路演提示词' }
    ];
    var st = {
      cfg: null,
      plans: null,
      keyAction: 'keep',
      showKey: false,
      usage: { current: 1, size: 8, chatType: '' },
      usageData: null
    };

    function billingLabel(code) {
      var m = st.plans && st.plans.billingModes && st.plans.billingModes[code];
      return m ? m.label : code;
    }
    function billingDesc(code) {
      var m = st.plans && st.plans.billingModes && st.plans.billingModes[code];
      return m ? m.description : '';
    }
    function providerLabel(code) {
      var m = st.plans && st.plans.providers && st.plans.providers[code];
      return m ? m.label : code;
    }
    function providerOptions() {
      var p = (st.plans && st.plans.providers) || {};
      return Object.keys(p).map(function (k) { return { value: k, label: p[k].label }; });
    }
    function money(v) {
      var n = Number(v || 0);
      return '¥' + (Math.round(n * 100) / 100).toFixed(2);
    }

    function quotaText() {
      var c = st.cfg;
      if (c.billingMode === 'BYOK') return '不消耗平台额度';
      if (c.billingMode === 'PREPAID') return money(c.balance);
      if (c.billingMode === 'PAY_PER_USE') return '先使用后结算';
      return c.remainingQuota + ' / ' + c.quota + ' 次';
    }
    function quotaHint() {
      var c = st.cfg;
      if (c.billingMode === 'BYOK') return '由你的服务商账户结算';
      if (c.billingMode === 'PREPAID') return '单次 ' + money(c.unitPrice) + '，可在下方充值';
      if (c.billingMode === 'PAY_PER_USE') return '单次 ' + money(c.unitPrice) + '，按流水累计';
      return '已用 ' + c.usedCount + ' 次，赠送额度用完可切换收费形式';
    }

    /** 构建当前表单对应的保存/测试请求体 */
    function buildBody(root) {
      var v = formValues(root.querySelector('#ac-form'));
      var keyVal = (root.querySelector('#ac-key').value || '').trim() || null;
      var keyAction = st.keyAction;
      // 密钥框为空时绝不发送 update，保持「为空 = 沿用已保存密钥」的语义
      if (!keyVal && keyAction === 'update') keyAction = 'keep';
      return {
        provider: v.provider || 'deepseek',
        billingMode: v.billingMode || 'FREE',
        apiKey: keyVal,
        keyAction: keyAction,
        baseUrl: v.baseUrl || null,
        model: v.model || null,
        status: v.status === undefined ? 1 : Number(v.status),
        unitPrice: v.unitPrice === undefined ? null : Number(v.unitPrice),
        remark: v.remark || null
      };
    }

    function html() {
      var c = st.cfg;
      var billingCards = BILLING_ORDER.map(function (code) {
        var active = c.billingMode === code;
        var badges = {
          FREE: badge('免费', 'green'),
          BYOK: badge('自带密钥', 'purple'),
          PREPAID: badge('余额扣费', 'cyan'),
          PAY_PER_USE: badge('按次记账', 'amber')
        };
        return '<button type="button" class="billing-card' + (active ? ' active' : '') + '" data-billing="' + code + '">' +
          '<div class="billing-hd">' + icon(code === 'FREE' ? 'sparkles' : code === 'BYOK' ? 'key' : code === 'PREPAID' ? 'trophy' : 'chart', 18) +
          '<b>' + esc(billingLabel(code)) + '</b>' + (badges[code] || '') + '</div>' +
          '<div class="billing-desc">' + esc(billingDesc(code)) + '</div></button>';
      }).join('');

      var keyPlaceholder = c.hasApiKey
        ? '已配置：' + esc(c.apiKeyMasked) + '（留空沿用，输入新密钥则覆盖）'
        : '粘贴你的 API Key，如 sk-...（BYOK 模式必填）';

      var tableRows = (st.usageData && st.usageData.records || []).map(function (r) {
        var typeLabel = (CHAT_TYPES.filter(function (t) { return t.value === r.chatType; })[0] || {}).label || r.chatType;
        var src = r.source === 'BYOK' ? badge('自带密钥', 'purple')
          : r.source === 'FALLBACK' ? badge('本地降级', 'gray') : badge('平台通道', 'cyan');
        var ok = Number(r.success) === 1 ? badge('成功', 'green') : badge('未成功', 'red');
        return '<tr>' +
          '<td class="small nowrap">' + fmt(r.createTime) + '</td>' +
          '<td><div class="cell-main">' + esc(typeLabel) + '</div><div class="cell-sub">' + esc(r.chatType) + '</div></td>' +
          '<td>' + src + '</td>' +
          '<td class="small">' + esc(billingLabel(r.billingMode)) + '</td>' +
          '<td class="small">' + esc(r.model || '—') + '</td>' +
          '<td class="small mono">' + (r.totalTokens || 0) + '</td>' +
          '<td class="small">' + money(r.cost) + '</td>' +
          '<td>' + ok + (r.message ? '<div class="cell-sub" style="max-width:220px;white-space:normal">' + esc(r.message) + '</div>' : '') + '</td>' +
          '</tr>';
      }).join('');

      return '<div id="ac-root">' +
        '<div class="stat-grid">' +
          statCard('当前收费形式', billingLabel(c.billingMode), 'key', 'purple', c.hasApiKey ? '已配置自带密钥' : '使用平台默认通道') +
          statCard('可用额度 / 余额', quotaText(), 'trophy', 'cyan', quotaHint()) +
          statCard('累计调用次数', String(c.totalCalls || 0), 'activity', 'green', '成功 ' + (c.successCalls || 0) + ' 次') +
          statCard('累计计费金额', money(c.totalCost), 'chart', 'amber', '累计 ' + (c.totalTokens || 0) + ' tokens') +
        '</div>' +

        '<div class="step-hint" style="margin-top:16px">' + icon('info', 16) +
          '<div>在这里配置你自己的大模型 API 与收费形式，配置仅对当前登录账号生效（<b>本人密钥经 AES 加密保存、页面只显示脱敏串</b>）。' +
          '未配置或停用自定义配置时，系统自动使用平台内置通道；AI 调用失败或额度不足时会自动切换本地规则模板，不影响其他功能。</div></div>' +

        '<div class="card" style="margin-top:16px">' +
          '<div class="card-hd"><h3>' + icon('key', 17) + '选择收费形式</h3>' +
            '<button type="button" class="btn btn-xs" id="ac-reset">' + icon('refresh', 13) + '恢复默认</button></div>' +
          '<div class="card-bd"><div class="billing-grid">' + billingCards + '</div></div>' +
        '</div>' +

        '<div class="card">' +
          '<div class="card-hd"><h3>' + icon('settings', 17) + 'API 接口配置</h3>' +
            '<span class="muted small">兼容 OpenAI Chat Completions 协议</span></div>' +
          '<div class="card-bd">' +
            '<form id="ac-form" autocomplete="off"><div class="form-grid">' +
              field('服务商', selectHtml('ac-provider', 'provider', providerOptions(), c.provider || 'deepseek'), { req: true }) +
              field('收费形式', '<input class="input" id="ac-mode-display" value="' + esc(billingLabel(c.billingMode)) + '" readonly>',
                { hint: '在上方卡片中切换收费形式' }) +
              field('API 接口地址', inputHtml('ac-baseUrl', 'baseUrl', c.baseUrl || '', { placeholder: '留空使用服务商默认地址' }),
                { full: true, hint: '例如 DeepSeek：https://api.deepseek.com；自定义服务商必填' }) +
              field('模型名称', inputHtml('ac-model', 'model', c.model || '', { placeholder: '留空使用服务商默认模型' }),
                { hint: '例如 deepseek-chat / gpt-4o-mini / qwen-plus' }) +
              field('单次计费单价（元）', inputHtml('ac-unitPrice', 'unitPrice', c.unitPrice, { type: 'number', step: '0.001', min: '0.001', max: '10', placeholder: '0.02' }),
                { hint: '预付费 / 按次计费时生效，范围 0.001—10 元' }) +
              field('API Key', '<div class="api-key-row">' +
                  '<input class="input" id="ac-key" type="password" autocomplete="new-password" placeholder="' + keyPlaceholder + '">' +
                  '<button type="button" class="btn btn-sm" id="ac-toggle-key" title="显示/隐藏密钥">' + icon('eye', 15) + '</button>' +
                  (c.hasApiKey ? '<button type="button" class="btn btn-sm" id="ac-clear-key" title="清空已保存密钥">' + icon('trash', 15) + '</button>' : '') +
                '</div>', { full: true, hint: '为空表示沿用已保存密钥；填写新密钥将加密覆盖。BYOK 模式必填，可在服务商官网申请' }) +
              field('启用状态', selectHtml('ac-status', 'status', [{ value: 1, label: '启用自定义配置' }, { value: 0, label: '停用并回退平台通道' }], c.status === 0 ? 0 : 1)) +
              field('备注', inputHtml('ac-remark', 'remark', c.remark || '', { placeholder: '选填，如用途或密钥归属说明' })) +
            '</div></form>' +
            '<div class="toolbar" style="margin-top:18px;justify-content:flex-end;border:none;padding:0">' +
              '<button type="button" class="btn btn-sm" id="ac-test">' + icon('activity', 14) + '测试连接</button>' +
              '<button type="button" class="btn btn-primary btn-sm" id="ac-save">' + icon('check', 14) + '保存配置</button>' +
            '</div>' +
            '<div id="ac-test-result" class="test-result" style="display:none"></div>' +
          '</div>' +
        '</div>' +

        (c.billingMode === 'PREPAID' ? '<div class="card">' +
          '<div class="card-hd"><h3>' + icon('trophy', 17) + '预付费余额充值</h3>' +
            '<span class="badge cyan">当前余额 ' + money(c.balance) + '</span></div>' +
          '<div class="card-bd"><div class="step-hint">演示环境提供模拟充值，不产生真实扣款；充值后按单次单价 ' + money(c.unitPrice) + ' 扣减。</div>' +
            '<div class="toolbar" style="margin-top:12px;border:none;padding:0">' +
              '<input class="input" id="ac-amount" type="number" min="1" max="1000" step="1" value="10" style="width:140px">' +
              '<button type="button" class="btn btn-soft btn-sm" id="ac-recharge">' + icon('plus', 14) + '充值</button>' +
            '</div></div></div>' : '') +

        '<div class="card">' +
          '<div class="card-hd"><h3>' + icon('info', 17) + '如何获取 API Key</h3></div>' +
          '<div class="card-bd"><div class="kv-grid">' +
            '<div class="kv"><label>DeepSeek 深度求索</label><div class="kv-val">访问 platform.deepseek.com 注册并创建 API Key，接口地址 <code>https://api.deepseek.com</code>，模型 <code>deepseek-chat</code>。</div></div>' +
            '<div class="kv"><label>OpenAI / 阿里云百炼 / 其他</label><div class="kv-val">在对应平台创建 API Key，选择服务商后系统自动填入默认地址与模型，也可切换「自定义」手动填写。</div></div>' +
          '</div></div></div>' +

        '<div class="card">' +
          '<div class="card-hd"><h3>' + icon('chart', 17) + '我的用量与计费流水</h3>' +
            '<select class="select" id="ac-type-q" style="width:auto;height:30px;font-size:12px"><option value="">全部业务</option>' +
              CHAT_TYPES.map(function (t) {
                return '<option value="' + t.value + '"' + (st.usage.chatType === t.value ? ' selected' : '') + '>' + t.label + '</option>';
              }).join('') + '</select></div>' +
          '<div class="card-bd flush"><div class="table-wrap"><table class="table">' +
            '<thead><tr><th>时间</th><th>业务</th><th>调用通道</th><th>收费形式</th><th>模型</th><th>Tokens</th><th>费用</th><th>结果</th></tr></thead>' +
            '<tbody>' + (tableRows || '<tr><td colspan="8">' + emptyHtml('暂无 AI 调用记录，可在「Spring AI 助手」体验后查看') + '</td></tr>') + '</tbody>' +
          '</table></div>' + pagerHtml(st.usageData, '条流水') + '</div>' +
        '</div>' +
      '</div>';
    }

    function bindEvents(root) {
      var form = root.querySelector('#ac-form');

      // 切换收费形式卡片（保留未保存的表单输入）
      root.querySelectorAll('.billing-card').forEach(function (btn) {
        btn.onclick = function () {
          var draft = buildBody(root);
          var mode = btn.getAttribute('data-billing');
          st.cfg.billingMode = mode;
          st.cfg.baseUrl = draft.baseUrl;
          st.cfg.model = draft.model;
          st.cfg.unitPrice = draft.unitPrice;
          st.cfg.remark = draft.remark;
          st.cfg.status = draft.status;
          st.cfg.provider = draft.provider;
          st.cfg.hasApiKey = st.cfg.hasApiKey || !!draft.apiKey;
          st.keyAction = st.keyAction === 'clear' ? 'keep' : st.keyAction;
          st.draftKey = draft.apiKey;
          renderContent();
          var keyEl2 = main.querySelector('#ac-key');
          if (keyEl2 && st.draftKey) keyEl2.value = st.draftKey;
        };
      });

      // 切换服务商自动填充默认地址与模型
      var providerEl = root.querySelector('#ac-provider');
      if (providerEl) providerEl.onchange = function () {
        var p = (st.plans.providers || {})[providerEl.value] || {};
        root.querySelector('#ac-baseUrl').value = p.baseUrl || '';
        root.querySelector('#ac-model').value = p.model || '';
      };

      // 显示/隐藏密钥
      var keyEl = root.querySelector('#ac-key');
      var toggleBtn = root.querySelector('#ac-toggle-key');
      if (keyEl) keyEl.oninput = function () {
        if (keyEl.value.trim()) st.keyAction = 'update';
        else if (st.keyAction === 'update') st.keyAction = 'keep';
      };
      if (toggleBtn) toggleBtn.onclick = function () {
        st.showKey = !st.showKey;
        keyEl.type = st.showKey ? 'text' : 'password';
      };
      var clearBtn = root.querySelector('#ac-clear-key');
      if (clearBtn) clearBtn.onclick = async function () {
        var ok = await confirmDialog('清空已保存的 API Key 后，自带密钥（BYOK）模式将无法调用，确定继续吗？',
          { title: '清空密钥', okText: '清空' });
        if (!ok) return;
        st.keyAction = 'clear';
        keyEl.value = '';
        st.cfg.hasApiKey = false;
        st.cfg.apiKeyMasked = '';
        toast('已标记清空密钥，请点击「保存配置」生效', 'info');
      };

      // 保存配置
      var saveBtn = root.querySelector('#ac-save');
      if (saveBtn) saveBtn.onclick = async function () {
        var body = buildBody(root);
        if (body.billingMode === 'BYOK' && !body.apiKey && !(st.cfg.hasApiKey && body.keyAction !== 'clear')) {
          toast('自带密钥模式需要先填写 API Key', 'error');
          keyEl.focus();
          return;
        }
        setBtnLoading(saveBtn, true, '保存中…');
        try {
          st.cfg = await api.put('/api/api-config', body);
          st.keyAction = 'keep';
          toast('API 配置已保存', 'success');
          await loadUsage();
          renderContent();
        } catch (e) { toast(e.message, 'error'); } finally { setBtnLoading(saveBtn, false); }
      };

      // 测试连接
      var testBtn = root.querySelector('#ac-test');
      if (testBtn) testBtn.onclick = async function () {
        var body = buildBody(root);
        var box = root.querySelector('#ac-test-result');
        setBtnLoading(testBtn, true, '测试中…');
        try {
          var res = await api.post('/api/api-config/test', body);
          box.style.display = 'block';
          box.className = 'test-result ok';
          box.innerHTML = icon('check', 15) + ' <b>连接成功</b> · 模型 ' + esc(res.model || '')
            + ' · 耗时 ' + (res.latencyMs || 0) + ' ms'
            + (res.preview ? '<div class="small" style="margin-top:4px">回复预览：' + esc(res.preview) + '</div>' : '');
          toast('API 连接成功', 'success');
        } catch (e) {
          box.style.display = 'block';
          box.className = 'test-result err';
          box.innerHTML = icon('alert', 15) + ' <b>连接失败</b> · ' + esc(e.message);
          toast('API 连接失败，请检查密钥、地址与模型', 'error');
        } finally { setBtnLoading(testBtn, false); }
      };

      // 恢复默认
      var resetBtn = root.querySelector('#ac-reset');
      if (resetBtn) resetBtn.onclick = async function () {
        var ok = await confirmDialog('恢复默认将删除你的 API 配置并回到平台免费额度，确定继续吗？',
          { title: '恢复默认配置', okText: '恢复默认' });
        if (!ok) return;
        try {
          st.cfg = await api.del('/api/api-config');
          st.keyAction = 'keep';
          toast('已恢复平台默认配置', 'success');
          await loadUsage();
          renderContent();
        } catch (e) { toast(e.message, 'error'); }
      };

      // 充值
      var rechargeBtn = root.querySelector('#ac-recharge');
      if (rechargeBtn) rechargeBtn.onclick = async function () {
        var amount = Number((root.querySelector('#ac-amount').value || '').trim());
        setBtnLoading(rechargeBtn, true, '充值中…');
        try {
          var res = await api.post('/api/api-config/recharge', { amount: amount });
          st.cfg.balance = res.balance;
          toast('充值成功，当前余额 ' + money(res.balance), 'success');
          renderContent();
        } catch (e) { toast(e.message, 'error'); } finally { setBtnLoading(rechargeBtn, false); }
      };

      // 业务类型筛选
      var typeQ = root.querySelector('#ac-type-q');
      if (typeQ) typeQ.onchange = function () {
        st.usage.chatType = typeQ.value;
        st.usage.current = 1;
        loadUsage().then(renderContent);
      };

      // 分页
      bindPager(root, st.usageData, function (p) {
        st.usage.current = p;
        loadUsage().then(renderContent);
      });
    }

    function renderContent() {
      main.innerHTML = html();
      bindEvents(main.querySelector('#ac-root'));
    }

    async function loadUsage() {
      try {
        st.usageData = await api.get('/api/api-config/usage?' + qs(st.usage));
      } catch (e) {
        st.usageData = { records: [], total: 0, current: 1, pages: 0 };
      }
    }

    main.innerHTML = loadingHtml();
    try {
      var results = await Promise.all([
        api.get('/api/api-config'),
        api.get('/api/api-config/plans'),
        loadUsage()
      ]);
      st.cfg = results[0];
      st.plans = results[1];
      renderContent();
    } catch (e) {
      main.innerHTML = errorHtml(e.message || '配置中心加载失败', 'ac-retry');
      var retry = document.getElementById('ac-retry');
      if (retry) retry.onclick = function () { PAGES.apiconfig.render(main); };
    }
  }
};
