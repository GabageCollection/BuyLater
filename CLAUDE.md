# CLAUDE.md

本项目的开发指引**统一维护在 [AGENTS.md](./AGENTS.md)**，请以该文件为唯一事实来源。

> 历史情况说明：本文件曾单独维护一份架构 / 数据模型 / 依赖版本说明，但与 `AGENTS.md` 逐渐分叉并出现互相矛盾的内容（数据库版本、Kotlin 版本、已删除的 `Budget` 模型与 `BuyLater*` 颜色体系、已不存在的 use case 等）。为避免继续误导，已合并到 `AGENTS.md`。

快速索引：

| 主题 | 位置 |
|---|---|
| 环境要求与构建/测试命令 | `AGENTS.md` → 环境要求 / 构建命令 |
| 分层与关键约定 | `AGENTS.md` → 架构分层 |
| 主题令牌与设计系统 | `AGENTS.md` → 主题系统 |
| 可复用 UI 组件 | `AGENTS.md` → 核心 UI 组件 |
| 数据模型与数据库迁移 | `AGENTS.md` → 数据模型 |
| 备份/恢复 | `AGENTS.md` → 其他功能入口 |
| 测试脚手架与约定 | `AGENTS.md` → 测试 |
| 依赖版本 | `AGENTS.md` → 依赖版本 |
| 编码规范 | `doc/coding.md` |
| 历史过程记录 | `doc/archive/` |
