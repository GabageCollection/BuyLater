# dsh-ui 统计看板

本地零依赖组件库 **dsh-ui**（npm 上的 `dsh-ui@1.0.0` 是空占位包，这里是自实现）+ 一个服务统计看板示例。

## 运行

由于使用了 ES Module，需通过 HTTP 服务打开（不能直接双击 html）：

```bash
cd "dsh self"
python -m http.server 8080
# 或 npx serve .
```

浏览器访问 http://localhost:8080

## 文件

| 文件 | 说明 |
|---|---|
| `dsh-ui/index.js` | 组件：statCard / badge / 可排序 table / barChart / section |
| `dsh-ui/styles.css` | 暗色主题样式（CSS 变量可换肤） |
| `index.html` / `app.js` | 看板示例：统计卡片 + QPS 条形图 + 可排序服务表 |

## 表格排序

- 点击任意表头按该列升序排序，再点切换为降序
- 数字列按数值比较，文本列用 `localeCompare`（含 `numeric: true`）
- 默认按 QPS 降序；`table.setData()` 更新数据时保留当前排序
