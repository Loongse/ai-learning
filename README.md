# ai-learning（端侧 AI 应用开发实战）

> 定位：在职移动端 / Android 开发（不是测试岗；写自动化测试只为提效），每周 5–8 小时，方向 A：端侧 AI 应用开发。
> 当前阶段：**Sprint 1 收口中**（W1/W3/W4/W5 已验收；W2 实现完成、故障注入待验证；NOTE 待本人重写）· 代码基线 commit `ab0efe6` · 路线图见 [ROADMAP.md](./ROADMAP.md)

## 1 个月后 5 分钟快速回顾入口

1. 先看下方 **Lab 索引表**，定位要回顾的实验与基线数据。
2. 读对应 lab 的 `NOTE.md`（个人手记，1 分钟唤醒直觉），再扫一眼 `README.md` 的「数据流图 + Mini-ADR」。
3. 进对应目录跑一遍 `./run-eval`，确认当前环境仍可复现。

## Lab 能力与基线索引

| Lab | 解决的核心问题 | 关键机制 / 参数 | 最新实测基线 | 入口文件 | 里程碑 Commit |
| --- | --- | --- | --- | --- | --- |
| [01-android-llm-baseline](./labs/01-android-llm-baseline/) | 结构化输出可靠性与评测闭环 | OkHttp 直连 REST、`responseSchema` + 二次校验、错误三分类与重试、L1–L3 评测、输入分类与本地短路、`--today` 固定基准日 | 主集 12/12 + 留出 8/8（共 20 条，`--today 2026-12-16`）；`gemini-3.5-flash-lite` | `src/main/kotlin/lab01/Main.kt` | `df33e2e` → `5f0755c` → `ab0efe6` |
| [02-mini-rag](./labs/02-mini-rag/) | 私有文档检索增强、引用与拒答防幻觉 | 标题感知分块 450/70 → 45 chunks、768d + 客户端 L2、`minScore=0.70` 短路、`responseSchema` 引用校验 | 5/5 PASS，Hit@K 3/3，短路 2/5，Tokens 2347/262，Avg 1615ms（不含 2 题短路） | `src/main/kotlin/lab02/Main.kt` | `838d021` → `ab0efe6` |

## 三条原则

Code-First，单目录自包含；应用先行，原理按需回补；端侧优先。

## 节奏

- 周初看 [ROADMAP.md](./ROADMAP.md) 拿本周任务；**保底规则**：最忙的一周至少提交 1 个最小可运行 commit；
- **Timebox**：单个实验卡 2 小时就记录坑并跳过；
- **熔断线**：连续 2 周无产出，回到最近一个已验收里程碑重排，不补历史债；
- 不按周写流水账，只在每个 Sprint 收口写 1 篇复盘。

## Sprint 复盘索引

- [Sprint 01：云端基线与评测工程化（W1–W5）](./weekly/sprint-01.md)

## 协作与文档规范

- 每个 lab 自包含：设计、决策、复现、基线只写在它的 `README.md`；`NOTE.md`（≤300 字）**由本人手写，AI 不代写**。
- 文档模板（模板 B / C）、反空洞硬约束、开工读档顺序、DoD 与 10 分钟自检法见 [labs/README.md](./labs/README.md)。
- 不设独立 docs/ADR 目录；环境变量样例见 [.env.example](./.env.example)，其余目录直接看仓库根目录。
