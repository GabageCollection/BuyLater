// @ts-check
const { test, expect } = require('@playwright/test');
const path = require('path');

// HTML 原型文件的基础路径
const BASE = `file://${path.resolve(__dirname, '../前端设计')}`;

test.describe('BuyLater 前端原型 — 首页 (mobile-home.html)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto(`${BASE}/mobile-home.html`);
    await page.waitForSelector('#statsGrid');
  });

  test('应显示状态统计网格（8个状态）', async ({ page }) => {
    const statItems = page.locator('.stat-item');
    await expect(statItems).toHaveCount(8);
  });

  test('应显示"共 N 件"商品总数', async ({ page }) => {
    const totalCount = page.locator('#totalCount');
    await expect(totalCount).toContainText('共');
    await expect(totalCount).toContainText('件');
  });

  test('应显示"即将到来的购物节"卡片', async ({ page }) => {
    const festivalList = page.locator('#festivalList');
    await expect(festivalList.locator('.home-festival-card').first()).toBeVisible();
  });

  test('应显示"最近添加"商品列表', async ({ page }) => {
    const recentList = page.locator('#recentList');
    await expect(recentList.locator('.recent-item').first()).toBeVisible();
  });

  test('FAB 悬浮按钮应存在于页面中', async ({ page }) => {
    const fab = page.locator('#fabBtn');
    await expect(fab).toBeVisible();
  });

  test('点击 FAB 应弹出添加商品的 BottomSheet', async ({ page }) => {
    await page.click('#fabBtn');
    const sheet = page.locator('#bottomsheet');
    await expect(sheet).toHaveClass(/visible/);
    await expect(page.locator('#addName')).toBeVisible();
    await expect(page.locator('#btnSave')).toBeVisible();
  });

  test('快速添加：输入名称+选类型+保存→关闭Sheet', async ({ page }) => {
    await page.click('#fabBtn');
    await page.waitForSelector('#bottomsheet.visible');

    // 输入商品名称
    await page.fill('#addName', 'Playwright 测试商品');

    // 选择第一个可用类型
    const firstCategory = page.locator('.category-opt').first();
    await firstCategory.click();

    // 点击保存
    await page.click('#btnSave');

    // 等待 Toast 出现
    await expect(page.locator('#toast.show')).toBeVisible({ timeout: 3000 });

    // Sheet 应关闭
    await expect(page.locator('#bottomsheet')).not.toHaveClass(/visible/, { timeout: 2000 });
  });
});

test.describe('BuyLater 前端原型 — 想买清单 (mobile-wishlist.html)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto(`${BASE}/mobile-wishlist.html`);
    await page.waitForSelector('#productList');
  });

  test('应显示商品列表', async ({ page }) => {
    const rows = page.locator('.product-row');
    // 至少有 1 个示例商品
    await expect(rows.first()).toBeVisible({ timeout: 3000 });
  });

  test('应显示搜索栏', async ({ page }) => {
    const searchInput = page.locator('#searchInput');
    await expect(searchInput).toBeVisible();
    await expect(searchInput).toHaveAttribute('placeholder', /搜索/);
  });

  test('搜索功能：输入关键词应过滤商品列表', async ({ page }) => {
    const searchInput = page.locator('#searchInput');
    await searchInput.fill('塞尔达');

    // 等待过滤生效
    await page.waitForTimeout(500);
    const rows = page.locator('.product-row');
    const count = await rows.count();
    // 应至少有一个包含"塞尔达"的商品
    expect(count).toBeGreaterThan(0);
    // 每个可见商品应包含搜索词
    for (let i = 0; i < count; i++) {
      const text = await rows.nth(i).locator('.pr-name').textContent();
      expect(text?.toLowerCase()).toContain('塞尔达');
    }
  });

  test('状态筛选：点击状态筛选标签应过滤商品', async ({ page }) => {
    // 点击"想买"状态筛选
    const statusChip = page.locator('#statusChips .filter-chip').filter({ hasText: '想买' });
    await statusChip.click();

    await page.waitForTimeout(500);
    const rows = page.locator('.product-row');
    const count = await rows.count();
    expect(count).toBeGreaterThan(0);

    // 所有可见商品的状态应为"想买"
    for (let i = 0; i < count; i++) {
      const statusChip = rows.nth(i).locator('.status-chip');
      await expect(statusChip).toContainText('想买');
    }
  });

  test('排序菜单：应能切换排序方式', async ({ page }) => {
    const sortBtn = page.locator('#sortBtn');
    await sortBtn.click();

    const sortMenu = page.locator('#sortMenu');
    await expect(sortMenu).toHaveClass(/visible/);

    // 点击"价格从高到低"
    const priceHigh = sortMenu.locator('.sort-option').filter({ hasText: '价格从高到低' });
    await priceHigh.click();

    // 排序菜单应关闭
    await expect(sortMenu).not.toHaveClass(/visible/);
  });

  test('底部导航：应可切换到首页和购物节', async ({ page }) => {
    // 点击底部导航"首页"
    const homeNav = page.locator('.bottom-nav .nav-item').filter({ hasText: '首页' });
    await homeNav.click();
    await page.waitForURL('**/mobile-home.html');
    expect(page.url()).toContain('mobile-home.html');
  });
});

test.describe('BuyLater 前端原型 — 购物节计划 (mobile-festival.html)', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto(`${BASE}/mobile-festival.html`);
    await page.waitForSelector('.view-toggle');
  });

  test('应显示三种视图切换标签', async ({ page }) => {
    const tabs = page.locator('.view-tab');
    await expect(tabs).toHaveCount(3);
    await expect(tabs.nth(0)).toContainText('按购物节');
    await expect(tabs.nth(1)).toContainText('按类型');
    await expect(tabs.nth(2)).toContainText('按状态');
  });

  test('默认应按购物节分组展示', async ({ page }) => {
    const festivalCards = page.locator('.f-group');
    await expect(festivalCards.first()).toBeVisible({ timeout: 3000 });
  });

  test('点击购物节分组应展开商品列表', async ({ page }) => {
    const firstGroup = page.locator('.f-group-header').first();
    await firstGroup.click();

    const items = page.locator('.f-items');
    await expect(items.first()).toBeVisible({ timeout: 2000 });
  });

  test('切换到"按类型"视图应正常工作', async ({ page }) => {
    const categoryTab = page.locator('#tabCategory');
    await categoryTab.click();

    await page.waitForTimeout(500);
    // 应有按类型展示的分组或提示
    const content = page.locator('#mainContent');
    await expect(content).not.toBeEmpty();
  });

  test('切换到"按状态"视图应正常工作', async ({ page }) => {
    const statusTab = page.locator('#tabStatus');
    await statusTab.click();

    await page.waitForTimeout(500);
    const content = page.locator('#mainContent');
    await expect(content).not.toBeEmpty();
  });
});

test.describe('BuyLater 前端原型 — 商品详情 (mobile-detail.html)', () => {
  test.beforeEach(async ({ page }) => {
    // 详情页需要商品 ID 参数
    await page.goto(`${BASE}/mobile-detail.html?id=p001`);
    await page.waitForSelector('#detailContent');
  });

  test('应显示商品名称和状态', async ({ page }) => {
    const heroName = page.locator('.detail-hero-name');
    await expect(heroName).toBeVisible();
    await expect(heroName).not.toBeEmpty();
  });

  test('应显示操作栏（标记已购买/标记已放弃/删除）', async ({ page }) => {
    const actionBar = page.locator('#actionBar');
    await expect(actionBar.locator('.btn').first()).toBeVisible();
    await expect(actionBar).toContainText('标记已购买');
    await expect(actionBar).toContainText('标记已放弃');
    await expect(actionBar).toContainText('删除');
  });

  test('点击编辑按钮应切换为编辑模式', async ({ page }) => {
    const editBtn = page.locator('#editToggle');
    await editBtn.click();

    // 编辑模式下应出现输入框
    const editName = page.locator('#editName');
    await expect(editName).toBeVisible({ timeout: 2000 });
  });

  test('标记已购买：应弹出价格输入提示', async ({ page }) => {
    // 监听 dialog（prompt）
    page.on('dialog', async (dialog) => {
      expect(dialog.type()).toBe('prompt');
      await dialog.accept('250');
    });

    // 点击"标记已购买"
    const buyBtn = page.locator('#actionBar .btn').filter({ hasText: '标记已购买' });
    await buyBtn.click();

    // 状态应变更为"已购买"
    await page.waitForTimeout(500);
    const statusChip = page.locator('.detail-hero-info .status-chip');
    await expect(statusChip).toContainText('已购买');
  });

  test('删除确认弹窗：点击删除→显示确认→取消→弹窗关闭', async ({ page }) => {
    const deleteBtn = page.locator('#actionBar .btn.btn-danger');
    await deleteBtn.click();

    // 确认弹窗应出现
    const modal = page.locator('#deleteModal');
    await expect(modal).toBeVisible({ timeout: 2000 });
    await expect(modal).toContainText('确认删除');

    // 点击取消
    const cancelBtn = modal.locator('.btn-secondary');
    await cancelBtn.click();

    // 弹窗应关闭
    await expect(modal).not.toBeVisible({ timeout: 1000 });
  });
});

test.describe('BuyLater 前端原型 — 完整用户流程', () => {
  test('核心闭环：添加商品→清单查看→首页统计→详情查看', async ({ page }) => {
    // Step 1: 首页添加商品
    await page.goto(`${BASE}/mobile-home.html`);
    await page.waitForSelector('#fabBtn');

    await page.click('#fabBtn');
    await page.waitForSelector('#bottomsheet.visible');
    await page.fill('#addName', 'E2E 测试商品 - 蓝牙耳机');
    await page.locator('.category-opt').first().click();
    await page.fill('#addCurrentPrice', '599');
    await page.fill('#addTargetPrice', '450');
    await page.click('#btnSave');
    await expect(page.locator('#toast.show')).toBeVisible({ timeout: 3000 });

    // Step 2: 切换到想买清单验证新商品在列表中
    await page.goto(`${BASE}/mobile-wishlist.html`);
    await page.waitForSelector('#productList');
    // 搜索我们刚添加的商品
    await page.fill('#searchInput', 'E2E 测试商品');
    await page.waitForTimeout(500);
    const rows = page.locator('.product-row');
    const count = await rows.count();
    expect(count).toBeGreaterThan(0);
    const productText = await rows.first().locator('.pr-name').textContent();
    expect(productText).toContain('E2E 测试商品');

    // Step 3: 回到首页验证统计数据
    await page.goto(`${BASE}/mobile-home.html`);
    await page.waitForSelector('#statsGrid');
    const totalCount = page.locator('#totalCount');
    await expect(totalCount).toBeVisible();

    // Step 4: 点击商品进入详情页
    await page.goto(`${BASE}/mobile-wishlist.html`);
    await page.waitForSelector('#productList');
    await page.fill('#searchInput', 'E2E 测试商品');
    await page.waitForTimeout(500);
    const firstRow = page.locator('.product-row').first();
    await firstRow.click();
    // 应跳转到详情页
    await page.waitForURL('**/mobile-detail.html*');
    const heroName = page.locator('.detail-hero-name');
    await expect(heroName).toContainText('E2E 测试商品');
  });
});
