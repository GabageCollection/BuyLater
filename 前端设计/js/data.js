/* ───────────────────────────────────────────────────────────────────
 * BuyLater — data.js
 * 示例数据 + localStorage 持久化 + 辅助函数
 * ─────────────────────────────────────────────────────────────────── */

const STORAGE_KEY = 'buylater_data';
const BUDGET_KEY = 'buylater_budgets';

/* === 商品分类 === */
const CATEGORIES = [
  { id: 'game-cart', name: '游戏卡带', icon: '🎮' },
  { id: 'digital-game', name: '数字游戏', icon: '💾' },
  { id: 'dlc', name: 'DLC/季票', icon: '📦' },
  { id: 'game-console', name: '游戏主机', icon: '🕹️' },
  { id: 'game-accessory', name: '游戏配件', icon: '🎧' },
  { id: 'digital', name: '数码产品', icon: '📱' },
  { id: 'peripheral', name: '电脑外设', icon: '⌨️' },
  { id: 'collectible', name: '收藏品', icon: '💎' },
  { id: 'daily', name: '日用品', icon: '🏠' },
  { id: 'food', name: '食品饮料', icon: '🛒' },
  { id: 'other', name: '其他', icon: '📌' },
];

/* === 商品状态 === */
const STATUSES = [
  { id: 'want', name: '想买', color: 'var(--status-want)', cssClass: 'want' },
  { id: 'cooling', name: '冷静中', color: 'var(--status-cooling)', cssClass: 'cooling' },
  { id: 'wait-price', name: '等降价', color: 'var(--status-wait-price)', cssClass: 'wait-price' },
  { id: 'wait-festival', name: '等购物节', color: 'var(--status-wait-festival)', cssClass: 'wait-festival' },
  { id: 'must-buy', name: '必买', color: 'var(--status-must-buy)', cssClass: 'must-buy' },
  { id: 'maybe', name: '可买可不买', color: 'var(--status-maybe)', cssClass: 'maybe' },
  { id: 'purchased', name: '已购买', color: 'var(--status-purchased)', cssClass: 'purchased' },
  { id: 'abandoned', name: '已放弃', color: 'var(--status-abandoned)', cssClass: 'abandoned' },
];

/* === 购物节 === */
const FESTIVALS = [
  { id: '618', name: '618', date: '2026-06-18', icon: '🛍️', color: '#ec4899' },
  { id: 'double11', name: '双11', date: '2026-11-11', icon: '🎉', color: '#f59e0b' },
  { id: 'double12', name: '双12', date: '2026-12-12', icon: '🎁', color: '#8b5cf6' },
  { id: 'steam-summer', name: 'Steam 夏促', date: '2026-06-25', icon: '☀️', color: '#06b6d4' },
  { id: 'steam-winter', name: 'Steam 冬促', date: '2026-12-22', icon: '❄️', color: '#3b82f6' },
  { id: 'new-year', name: '年货节', date: '2027-01-10', icon: '🧧', color: '#ef4444' },
  { id: 'back-school', name: '开学季', date: '2026-09-01', icon: '📚', color: '#10b981' },
];

/* === 预设标签 === */
const PRESET_TAGS = [
  { id: 'hoard', name: '囤货', type: 'general' },
  { id: 'friend-rec', name: '朋友推荐', type: 'general' },
  { id: 'new-release', name: '新品发售', type: 'general' },
  { id: 'secondhand-ok', name: '二手可', type: 'general' },
  { id: 'limited', name: '限定版', type: 'attr' },
  { id: 'physical', name: '实体卡带', type: 'attr' },
  { id: 'digital-ver', name: '数字版', type: 'attr' },
];

/* === 平台标签 === */
const PLATFORM_TAGS = ['Switch', 'PlayStation', 'Xbox', 'Steam', 'PC', 'Mobile'];

/* === 示例商品数据 === */
const SAMPLE_PRODUCTS = [
  {
    id: 'p001',
    name: '塞尔达传说：王国之泪',
    category: 'game-cart',
    status: 'want',
    currentPrice: 320,
    targetPrice: 280,
    tags: ['实体卡带', 'Switch'],
    festivalTags: ['double11'],
    targetDate: null,
    releaseDate: '2023-05-12',
    coolingDays: 0,
    coolingStart: null,
    series: '塞尔达系列',
    note: '等双11好价，不急',
    priority: 4,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-05-20T10:30:00Z',
    updatedAt: '2026-06-10T08:15:00Z',
  },
  {
    id: 'p002',
    name: 'Steam Deck OLED 512GB',
    category: 'game-console',
    status: 'wait-price',
    currentPrice: 4200,
    targetPrice: 3800,
    tags: ['新品发售', 'Steam'],
    festivalTags: ['618'],
    targetDate: null,
    releaseDate: '2023-11-16',
    coolingDays: 0,
    coolingStart: null,
    series: null,
    note: '等618降价，目标3800以下',
    priority: 5,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-04-15T14:20:00Z',
    updatedAt: '2026-06-08T12:00:00Z',
  },
  {
    id: 'p003',
    name: '飞利浦空气炸锅 HD9650',
    category: 'daily',
    status: 'cooling',
    currentPrice: 299,
    targetPrice: null,
    tags: ['朋友推荐'],
    festivalTags: [],
    targetDate: null,
    releaseDate: null,
    coolingDays: 3,
    coolingStart: '2026-06-11T09:00:00Z',
    series: null,
    note: '被同事种草，先冷静3天',
    priority: 3,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-06-11T09:00:00Z',
    updatedAt: '2026-06-11T09:00:00Z',
  },
  {
    id: 'p004',
    name: 'AirPods Pro 第三代',
    category: 'digital',
    status: 'wait-festival',
    currentPrice: 1899,
    targetPrice: 1600,
    tags: ['新品发售'],
    festivalTags: ['double11'],
    targetDate: null,
    releaseDate: '2025-09-20',
    coolingDays: 0,
    coolingStart: null,
    series: 'Apple 生态',
    note: '等双11折扣，心理价位1600',
    priority: 4,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-03-01T16:00:00Z',
    updatedAt: '2026-06-01T10:00:00Z',
  },
  {
    id: 'p005',
    name: '空洞骑士：丝之歌',
    category: 'digital-game',
    status: 'want',
    currentPrice: 168,
    targetPrice: 100,
    tags: ['数字版', 'Steam'],
    festivalTags: ['steam-summer'],
    targetDate: null,
    releaseDate: null,
    coolingDays: 0,
    coolingStart: null,
    series: null,
    note: '等发售+夏促折扣',
    priority: 3,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-06-01T20:00:00Z',
    updatedAt: '2026-06-01T20:00:00Z',
  },
  {
    id: 'p006',
    name: 'Keychron K8 Pro 机械键盘',
    category: 'peripheral',
    status: 'must-buy',
    currentPrice: 598,
    targetPrice: 550,
    tags: ['新品发售'],
    festivalTags: ['618'],
    targetDate: '2026-06-20',
    releaseDate: null,
    coolingDays: 0,
    coolingStart: null,
    series: null,
    note: '旧键盘坏了，618必买',
    priority: 5,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-06-05T18:00:00Z',
    updatedAt: '2026-06-12T09:00:00Z',
  },
  {
    id: 'p007',
    name: '宝可梦 朱',
    category: 'game-cart',
    status: 'maybe',
    currentPrice: 280,
    targetPrice: null,
    tags: ['实体卡带', 'Switch'],
    festivalTags: [],
    targetDate: null,
    releaseDate: '2022-11-18',
    coolingDays: 0,
    coolingStart: null,
    series: '宝可梦系列',
    note: '想补课但手头游戏太多',
    priority: 2,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-05-10T12:00:00Z',
    updatedAt: '2026-05-10T12:00:00Z',
  },
  {
    id: 'p008',
    name: 'Nintendo Switch OLED',
    category: 'game-console',
    status: 'purchased',
    currentPrice: 2100,
    targetPrice: 1900,
    tags: ['新品发售', 'Switch'],
    festivalTags: ['618'],
    targetDate: null,
    releaseDate: '2021-10-08',
    coolingDays: 0,
    coolingStart: null,
    series: null,
    note: '618已入手',
    priority: 5,
    actualPrice: 1899,
    purchasedAt: '2026-06-18T10:30:00Z',
    createdAt: '2026-04-20T09:00:00Z',
    updatedAt: '2026-06-18T10:30:00Z',
  },
  {
    id: 'p009',
    name: 'Dell 27寸 4K 显示器 U2723QE',
    category: 'peripheral',
    status: 'abandoned',
    currentPrice: 1599,
    targetPrice: null,
    tags: [],
    festivalTags: [],
    targetDate: null,
    releaseDate: null,
    coolingDays: 0,
    coolingStart: null,
    series: null,
    note: '桌子不够大，放弃了',
    priority: 3,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-03-15T11:00:00Z',
    updatedAt: '2026-05-20T14:00:00Z',
  },
  {
    id: 'p010',
    name: '初音未来 十周年纪念手办',
    category: 'collectible',
    status: 'want',
    currentPrice: 899,
    targetPrice: 700,
    tags: ['限定版'],
    festivalTags: ['double11'],
    targetDate: null,
    releaseDate: null,
    coolingDays: 14,
    coolingStart: null,
    series: '初音系列',
    note: '限定版，双11蹲好价',
    priority: 3,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-06-08T22:00:00Z',
    updatedAt: '2026-06-08T22:00:00Z',
  },
  {
    id: 'p011',
    name: '花王洗衣液 替换装 3包装',
    category: 'daily',
    status: 'want',
    currentPrice: 45,
    targetPrice: null,
    tags: ['囤货'],
    festivalTags: ['double12'],
    targetDate: null,
    releaseDate: null,
    coolingDays: 0,
    coolingStart: null,
    series: null,
    note: '家里快用完了，双12囤',
    priority: 2,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-06-10T07:30:00Z',
    updatedAt: '2026-06-10T07:30:00Z',
  },
  {
    id: 'p012',
    name: '进击的巨人 全套漫画',
    category: 'collectible',
    status: 'wait-festival',
    currentPrice: 680,
    targetPrice: 550,
    tags: ['新品发售'],
    festivalTags: ['618'],
    targetDate: null,
    releaseDate: null,
    coolingDays: 0,
    coolingStart: null,
    series: '进击的巨人',
    note: '收全套，618蹲折扣',
    priority: 4,
    actualPrice: null,
    purchasedAt: null,
    createdAt: '2026-05-28T15:00:00Z',
    updatedAt: '2026-06-02T09:00:00Z',
  },
];

/* === 示例预算 === */
const SAMPLE_BUDGETS = [
  { id: 'b001', name: '618 预算', amount: 5000, type: 'festival', festivalTag: '618', month: null },
  { id: 'b002', name: '双11 预算', amount: 3000, type: 'festival', festivalTag: 'double11', month: null },
  { id: 'b003', name: '6月月度预算', amount: 1500, type: 'monthly', festivalTag: null, month: '2026-06' },
];

/* === 存储层 === */
function loadProducts() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch (e) { /* ignore */ }
  localStorage.setItem(STORAGE_KEY, JSON.stringify(SAMPLE_PRODUCTS));
  return JSON.parse(JSON.stringify(SAMPLE_PRODUCTS));
}

function saveProducts(products) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(products));
}

function loadBudgets() {
  try {
    const raw = localStorage.getItem(BUDGET_KEY);
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch (e) { /* ignore */ }
  localStorage.setItem(BUDGET_KEY, JSON.stringify(SAMPLE_BUDGETS));
  return JSON.parse(JSON.stringify(SAMPLE_BUDGETS));
}

function saveBudgets(budgets) {
  localStorage.setItem(BUDGET_KEY, JSON.stringify(budgets));
}

/* === 辅助查询函数 === */
function getCategoryById(id) {
  return CATEGORIES.find(c => c.id === id) || CATEGORIES[CATEGORIES.length - 1];
}

function getStatusById(id) {
  return STATUSES.find(s => s.id === id) || STATUSES[0];
}

function getFestivalById(id) {
  return FESTIVALS.find(f => f.id === id);
}

function getProductsByStatus(products, statusId) {
  return products.filter(p => p.status === statusId);
}

function getProductsByCategory(products, categoryId) {
  return products.filter(p => p.category === categoryId);
}

function getProductsByFestival(products, festivalId) {
  return products.filter(p => p.festivalTags.includes(festivalId));
}

function getProductById(products, id) {
  return products.find(p => p.id === id);
}

function getStatusCounts(products) {
  const counts = {};
  STATUSES.forEach(s => { counts[s.id] = 0; });
  products.forEach(p => { counts[p.status] = (counts[p.status] || 0) + 1; });
  return counts;
}

function getDaysUntil(dateStr) {
  const now = new Date();
  const target = new Date(dateStr);
  const diff = target.getTime() - now.getTime();
  return Math.max(0, Math.ceil(diff / (1000 * 60 * 60 * 24)));
}

function getCoolingRemaining(product) {
  if (!product.coolingStart || !product.coolingDays) return null;
  const start = new Date(product.coolingStart);
  const end = new Date(start.getTime() + product.coolingDays * 24 * 60 * 60 * 1000);
  const now = new Date();
  if (now >= end) return 0;
  const diff = end.getTime() - now.getTime();
  const days = Math.floor(diff / (1000 * 60 * 60 * 24));
  const hours = Math.floor((diff % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));
  return { days, hours, expired: false };
}

function generateId() {
  return 'p' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);
}

function createProduct(data) {
  const now = new Date().toISOString();
  return {
    id: generateId(),
    name: data.name || '',
    category: data.category || 'other',
    status: data.status || 'want',
    currentPrice: data.currentPrice || null,
    targetPrice: data.targetPrice || null,
    tags: data.tags || [],
    festivalTags: data.festivalTags || [],
    targetDate: data.targetDate || null,
    releaseDate: data.releaseDate || null,
    coolingDays: data.coolingDays || 0,
    coolingStart: data.coolingStart || null,
    series: data.series || null,
    note: data.note || null,
    priority: data.priority || 3,
    actualPrice: null,
    purchasedAt: null,
    createdAt: now,
    updatedAt: now,
  };
}

function computeFestivalStats(products, festivalId) {
  const items = products.filter(p => p.festivalTags.includes(festivalId));
  const currentTotal = items.reduce((sum, p) => sum + (p.currentPrice || 0), 0);
  const targetTotal = items.reduce((sum, p) => sum + (p.targetPrice || p.currentPrice || 0), 0);
  const purchased = items.filter(p => p.status === 'purchased');
  const purchasedTotal = purchased.reduce((sum, p) => sum + (p.actualPrice || p.currentPrice || 0), 0);
  return { items, count: items.length, currentTotal, targetTotal, purchasedTotal, purchasedCount: purchased.length };
}

/* === 排序函数 === */
function sortProducts(products, sortBy) {
  const sorted = [...products];
  switch (sortBy) {
    case 'newest':
      return sorted.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    case 'oldest':
      return sorted.sort((a, b) => new Date(a.createdAt) - new Date(b.createdAt));
    case 'price-high':
      return sorted.sort((a, b) => (b.currentPrice || 0) - (a.currentPrice || 0));
    case 'price-low':
      return sorted.sort((a, b) => (a.currentPrice || 0) - (b.currentPrice || 0));
    case 'priority':
      return sorted.sort((a, b) => (b.priority || 0) - (a.priority || 0));
    default:
      return sorted;
  }
}
