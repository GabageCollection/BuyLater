/* Current design contract, 2026-10-16. Demo storage is not an Android backup. */
(() => {
  const page = location.pathname.split('/').pop();
  const terminal = p => ['bought', 'abandoned'].includes(p.status);
  const planned = p => p.target ?? p.price;
  const amount = n => n == null ? '未设置' : '¥' + Number(n).toLocaleString('zh-CN', { maximumFractionDigits: 2 });
  const waiting = p => ['cooling', 'waiting_price', 'waiting_festival', 'waiting_date'].includes(p.status);
  const node = (tag, text, cls = '') => { const e = document.createElement(tag); e.textContent = text; e.className = cls; return e; };
  const viewAll = group => 'buylater-products.html' + (group ? '?status=' + group : '');
  document.querySelectorAll('.dock-btn[data-tab="lists"] span').forEach(e => { e.textContent = '概览'; });
  if (typeof fmtPrice === 'function') fmtPrice = amount;
  if (typeof products === 'undefined') return;

  if (page === 'buylater-home.html') {
    const listSection = node('section', '', 'audit-lists');
    document.querySelector('#decisionSection').after(listSection);
    const oldRender = render;
    render = () => {
      oldRender();
      const title = document.querySelector('h1'); if (title) title.textContent = '概览';
      listSection.replaceChildren(node('h2', '我的清单'));
      const grid = node('div', '', 'audit-grid'); listSection.append(grid);
      lists.forEach(l => {
        const count = products.filter(p => !terminal(p) && (p.listIds || []).includes(l.id)).length;
        const a = node('a', l.name + ' · ' + count + ' 件', 'audit-card');
        a.href = 'buylater-list-detail.html?id=' + encodeURIComponent(l.id); grid.append(a);
      });
      const due = decisionItems();
      const wait = products.filter(waiting);
      const excluded = new Set([...due.slice(0, 3), ...wait.slice(0, 3)].map(p => p.id));
      const recent = products.filter(p => !terminal(p) && !excluded.has(p.id)).sort((a, b) => b.createdAt - a.createdAt).slice(0, 3);
      const recentSection = document.querySelector('#recentSection');
      recentSection.innerHTML = recent.length ? '<div class="sec-head"><h2>其他最近记录</h2></div><div class="stack">' + recent.map(productRow).join('') + '</div>' : '';
      if (!products.some(p => !terminal(p))) {
        recentSection.append(node('p', products.length ? '暂时没有待办计划，历史记录仍在全部商品中。' : '点右下角 +，记下第一件想买的东西。', 'audit-card'));
      }
      const ws = document.querySelector('#waitingSection');
      ws.innerHTML = wait.length ? '<div class="sec-head"><h2>等待中 · ' + wait.length + ' 件</h2><a href="' + viewAll('waiting') + '">查看全部</a></div><div class="stack">' + wait.slice(0, 3).map(productRow).join('') + '</div>' : '';
      const dh = document.querySelector('#decisionSection .sec-head');
      if (dh) { dh.querySelector('.sec-meta')?.remove(); const a = node('a', '查看全部 · ' + due.length + ' 件'); a.href = viewAll('decision'); dh.append(a); }
      document.querySelectorAll('.dcard').forEach(card => {
        card.querySelector('.chip')?.remove();
        const waitButton = card.querySelector('[data-action="wait"]'); if (waitButton) waitButton.textContent = '7 天后再看';
        const b = node('button', '不再需要，放弃', 'audit-text-button'); b.dataset.action = 'abandon'; b.dataset.id = card.querySelector('[data-id]').dataset.id; card.append(b);
      });
      const fest = nextFestival();
      const related = products.filter(p => !terminal(p) && p.festivalId === fest.id);
      const fs = document.querySelector('#festivalSection');
      if (!related.length) fs.replaceChildren(node('p', '下个购物节：' + fest.name + ' · ' + new Date(fest.ts).toLocaleDateString('zh-CN'), 'audit-compact'));
      else fs.querySelector('.sec-meta')?.remove();
    };
    document.querySelector('#scroll').addEventListener('click', e => {
      const b = e.target.closest('[data-action]'); if (!b) return;
      const p = products.find(p => p.id === b.dataset.id);
      if (!p || !['wait', 'buy', 'abandon'].includes(b.dataset.action)) return;
      e.stopImmediatePropagation();
      if (b.dataset.action === 'wait') { p.status = 'cooling'; p.coolingStartAt = Date.now(); p.coolingEndAt = Date.now() + 7 * 864e5; }
      if (b.dataset.action === 'abandon') p.status = 'abandoned';
      if (b.dataset.action === 'buy') {
        const raw = prompt('实际成交价（可选，留空使用当前价）', p.price ?? ''); if (raw === null) return;
        if (raw && (!Number.isFinite(Number(raw)) || Number(raw) < 0)) { toast('请输入有效金额'); return; }
        p.status = 'bought'; p.purchasedAt = Date.now(); p.purchasedPrice = raw ? Number(raw) : p.price;
      }
      p.updatedAt = Date.now(); saveProducts(products); render();
    }, true);
    render();
  }

  if (page === 'buylater-products.html') {
    STATUS_GROUP_MAP.recording = ['captured']; STATUS_GROUP_MAP.waiting = ['cooling', 'waiting_price', 'waiting_festival', 'waiting_date'];
    const initial = new URLSearchParams(location.search).get('status'); if (STATUS_GROUP_MAP[initial]) filter.status = initial;
    applyFilter = list => list.filter(p => {
      if (filter.status !== 'all' && !STATUS_GROUP_MAP[filter.status].includes(p.status)) return false;
      const ids = p.listIds || [];
      if ((filter.unlisted || filter.lists.size) && !(filter.unlisted && !ids.length) && !ids.some(id => filter.lists.has(id))) return false;
      if (filter.fest !== 'all' && p.festivalId !== filter.fest) return false;
      if (filter.category && p.category !== filter.category) return false;
      if (filter.priority && (p.priority || 'optional') !== filter.priority) return false;
      const price = planned(p);
      return filter.price === 'all' || (price != null && (filter.price === 'low' ? price < 500 : filter.price === 'mid' ? price >= 500 && price <= 2000 : price > 2000));
    });
    const oldCount = activeFilterCount;
    activeFilterCount = () => oldCount() + (filter.category ? 1 : 0) + (filter.priority ? 1 : 0);
    const oldOpts = renderFilterOpts;
    const extra = node('div'); document.querySelector('#filterSheet .sheet-foot').before(extra);
    renderFilterOpts = () => {
      oldOpts(); extra.replaceChildren();
      [['category', '商品类型', CATS], ['priority', '优先级', [['must', '高优先级'], ['optional', '想要'], ['casual', '只是看看']]]].forEach(([key, label, options]) => {
        const group = node('div', '', 'field'); group.append(node('span', label, 'field-label')); const row = node('div', '', 'pill-row'); group.append(row);
        [[null, '全部'], ...options].forEach(([value, text]) => {
          const button = node('button', text, 'pill-opt' + ((filter[key] || null) === value ? ' selected' : ''));
          button.type = 'button'; button.setAttribute('aria-pressed', String((filter[key] || null) === value));
          button.onclick = e => { e.stopPropagation(); filter[key] = value; renderFilterOpts(); render(); }; row.append(button);
        }); extra.append(group);
      });
    };
    document.querySelector('#filterClear').addEventListener('click', () => { filter.category = null; filter.priority = null; }, true);
    const oldHeader = renderHeader;
    renderHeader = () => {
      oldHeader();
      const active = products.filter(p => !terminal(p)).length;
      document.querySelector('#headerEyebrow').textContent = activeFilterCount() ? '匹配 ' + applyFilter(products).length + ' 件 · 已选 ' + activeFilterCount() + ' 项筛选' : '活跃 ' + active + ' 件 · 历史 ' + (products.length - active) + ' 件';
    };
    document.querySelector('#fPrice').previousElementSibling.textContent = '计划价（目标价优先）';
    render();
  }

  if (page === 'buylater-list-detail.html' && list) {
    let historyVisible = false;
    const allMembers = () => products.filter(p => (p.listIds || []).includes(list.id));
    members = () => allMembers().filter(p => terminal(p) === historyVisible);
    renderHead = () => {
      const active = allMembers().filter(p => !terminal(p));
      const total = active.reduce((sum, p) => sum + (planned(p) ?? 0), 0);
      const unknown = active.filter(p => planned(p) == null).length;
      const head = document.querySelector('#listHead');
      head.classList.add('audit-card');
      head.replaceChildren(node('p', '活跃 ' + active.length + ' 件', 'num'));
      if (list.description) head.append(node('p', list.description));
      head.append(node('p', '已计划 ' + amount(total) + (unknown ? ' · ' + unknown + ' 件价格待补充' : ''), 'num'));
      if (list.budget != null) head.append(node('p', '预算 ' + amount(list.budget) + (total > list.budget ? ' · 超出 ' + amount(total - list.budget) : ' · 剩余 ' + amount(list.budget - total)), 'num'));
      const toggle = node('button', historyVisible ? '返回活跃计划' : '查看历史记录', 'audit-text-button');
      toggle.onclick = () => { historyVisible = !historyVisible; render(); }; head.append(toggle);
      document.querySelector('#topTitle').textContent = list.name;
    };
    render();
  }

  if (page === 'buylater-product-detail.html' && product) {
    availableActions = p => {
      const remove = { id: 'delete', label: '删除商品' }, abandon = { id: 'abandon', label: '放弃' }, buy = { id: 'bought', label: '标记已购买' }, cool = { id: 'cool_again', label: '再冷静 7 天' };
      if (terminal(p)) return [{ id: 'recapture', label: '重新想买', primary: true }, remove];
      if (['review_due', 'ready_to_buy'].includes(p.status)) return [{ ...buy, primary: true }, cool, abandon, remove];
      if (p.status === 'captured') return [{ ...cool, primary: true }, buy, abandon, remove];
      return [{ id: 'edit', label: '调整计划', primary: true }, ...(p.status === 'cooling' ? [{ id: 'skip_cooling', label: '结束冷静，回顾一下' }] : [cool]), buy, abandon, remove];
    };
    const oldAction = handleAction;
    handleAction = id => {
      if (id === 'edit') { openEditSheet(); return; }
      if (id === 'recapture' && !confirm('将清除购买/放弃结果及目标价、购物节、提醒日期和冷静期，保留商品基本信息。继续？')) return;
      if (id === 'recapture') ['target', 'festivalId', 'festivalDate', 'reminderDate', 'coolingStartAt', 'coolingEndAt'].forEach(key => delete product[key]);
      if (id === 'cool_again') product.coolingStartAt = Date.now();
      oldAction(id);
    };
    const oldContent = renderContent;
    renderContent = () => {
      oldContent();
      const record = document.querySelector('[data-od-id="sec-record"]');
      if (record && !terminal(product)) record.replaceWith(node('p', '最后修改 · ' + relativeTime(product.updatedAt), 'audit-compact'));
      if (product.platform || product.seriesName) {
        const leads = node('section', '', 'card'); leads.append(node('h2', '购买线索', 'card-title'));
        if (product.platform) leads.append(node('p', '平台 · ' + product.platform));
        if (product.seriesName) leads.append(node('p', '系列 · ' + product.seriesName));
        document.querySelector('#scroll').append(leads);
      }
      if (product.url) {
        try { const url = new URL(product.url); if (['https:', 'http:'].includes(url.protocol) && !url.username) {
          const a = node('a', '打开商品链接', 'audit-card'); a.href = url.href; a.target = '_blank'; a.rel = 'noopener noreferrer'; document.querySelector('#scroll').append(a);
        } } catch (_) { /* Invalid legacy links are not actionable. */ }
      }
    };
    renderAll();
  }
})();
