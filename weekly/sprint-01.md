# Sprint 01 收口复盘（W1–W5：云端基线与评测工程化）

> 周期：`2026-12-15` ~ `2026-12-16`（集中冲刺）｜ 收口 Commit：`ab0efe6`（代码+评测）+ `4b5f544`（文档重构）+ `1e34b55`（文档审计修正）｜ 包含：`labs/01-android-llm-baseline`、`labs/02-mini-rag`
> 环境：JDK 17 / Kotlin 2.0.21 / OkHttp 4.12.0 / kotlinx.serialization 1.7.3 ｜ 模型：generation `gemini-3.5-flash-lite`（lab02 复测切 `gemini-3.1-flash-lite`，因 3.5 当日 429）、embedding `gemini-embedding-001`（768d）

## 1. 目标达成对照

| 计划项（对应 ROADMAP） | 实际交付路径 | 实测验收结果 | 状态 |
| --- | --- | --- | --- |
| W1 起步跑通 baseline | `labs/01-android-llm-baseline/`（CLI `Main.kt`、`GeminiClient.kt`、`TodoParser.kt`、`EvalRunner.kt`） | v1 旧 10 条集 8/10 → v2 10/10；扩到 20 条后主集 12/12、留出 8/8；`./run-eval` 闭环跑通 | Done（`df33e2e`/`5f0755c`/`ab0efe6`） |
| W2 客户端工程化 | `GeminiClient.kt`、`TodoParser.kt`、`prompts/v1.txt` | 超时 5/20/35s、重试 2 次（1s→3s）、错误三分类、`responseSchema`（仅结构约束）+ 二次校验均实现；故障注入未逐项脚本化验证 | 实现完成 / 故障注入待补 |
| W3 评测闭环 | `EvalRunner.kt`、`cases.jsonl` (12)、`cases-holdout.jsonl` (8)、`run-eval` | 主集 12 + 留出 8 = **20 条**；新增 c11/c12 与 h05–h08；`--today 2026-12-16` 固定基准日；L1/L2/L3 + `NONE` 哨兵 + Avg/P95 + Token + `eval-runs/` | Done（`ab0efe6`） |
| W4 Prompt / 模型迭代 | `prompts/v2.txt`、`cases-holdout.jsonl` | v1 8/10 → v2 10/10（旧 10 条集）；留出 4→8 后 8/8；空输入代码短路 0ms；`NOTE.md` 有 v1/v2 对比数据 | Done（`5f0755c` `ab0efe6`） |
| W5 最小 RAG 收口 | `labs/02-mini-rag/`（8 个 Kotlin 文件、`prompts/rag_v1.txt`、`eval/questions.jsonl`、`corpus/` 4 份快照） | 45 chunks；5/5 PASS；Hit@K 3/3；`minScore=0.70` 短路 2/5；Tokens 2347/262；q2 收紧 + q5 `forbid_contain` 后复测通过 | Done（`838d021` `ab0efe6`） |
| Sprint 1 交付说明 | 本文件 + 两个 lab 的 `README.md` | 架构图、代码地图、Mini-ADR、失败实录、基线与限制已固化 | Done |

> 说明：原 `labs/02-mini-rag/SPRINT1_DELIVERY.md` 已合并进本文件并删除，避免同一份 Sprint 说明留在 lab 目录里造成多处维护。

## 2. 演进决策链（为什么长成现在这样）

- `c292654`（2026-12-15）：初始化 `ai-learning` 仓库。
- `022e6dc`：结构瘦身——删掉 `01~06` 主题目录、`datasets/`、`papers/`、`resources/`、`prompts/`、`notes/`、`docs/`，统一为 `README + ROADMAP + labs + projects + weekly`；ROADMAP 从 24 周线性计划改为 3 个可独立交付的 Sprint；新建 lab01 任务卡与 10 条 `cases.jsonl`。
- `23c0e6e`：Sprint 1 压缩到 W1–W5（原 8 周），Sprint 2 改为 W6–W15、Sprint 3 为 W16–W24；每 lab 内 `prompts/` 版本化；`cases.jsonl` 增加 `type` 字段。
- `63096e6`：更正定位为「移动端 / Android 开发（非测试岗），自动化测试只是提效与验证手段」。
- `df33e2e`：lab01 落地可运行 Kotlin/JVM 工程（OkHttp + `responseSchema` + L1–L3 + `run-eval`）；首跑 v1 8/10（c05 空输入幻觉、c10 注入保守为空）；ROADMAP 纳入按 vivo X200s 定制的 Sprint 2 方案（LiteRT-LM 主线）。
- `5f0755c`：lab01 Prompt v2（输入 A/B/C 分类 + few-shot）+ 空输入本地短路 + 首版留出集 4 条；主集 10/10、留出 4/4。
- `838d021`：lab02 Mini RAG 落地（45 chunks、768d + 客户端 L2 归一化、`minScore=0.70` 短路、引用校验 + Hit@K）；补 Sprint 1 交付说明。
- `4b5f544`：按「根 README 索引 + 单 lab README 工程真相 + 本人手写 NOTE + 单 Sprint 复盘」重排文档——新增 `labs/README.md` 模板 B/C、反空洞五项硬绑定与 DoD；`weekly/sprint-01.md` 替代并删除 lab02 旧 `SPRINT1_DELIVERY.md`；ROADMAP 加 Sprint 1 状态行。
- `1e34b55`：对照代码的文档审计修正——W2 状态、模板 D 定义、lab02 `AnswerParser` 契约、`ask` 不自动重建索引、Retry-After 精确表述、补回 L1–L3/Hit@K 规则表、`.env.example` 可选变量。
- `ab0efe6`：S1 收口修复——lab01 加 `--today` 与 `NONE` 日期哨兵、删 schema 业务 description 与死字段、`run-eval` 默认 v2/TODAY；扩 c11/c12 与 h05–h08 至 20 条并重跑（12/12、8/8）；lab02 `embedQuery` 异常转 `[EMBED]` callError、q2 `must_contain` 加「协议/约束/语义」、q5 加 `forbid_contain` 并复测 5/5。

## 3. 可复用到下个 Sprint 的工程模式

1. **结构化输出三件套**：`responseMimeType=application/json` + `responseSchema` + 客户端二次校验。Schema 只放类型/枚举/可空/必填，不放业务 description；语义全写 Prompt；`responseSchema` 拦不住截断，客户端仍要查键集合/枚举/范围/日期。 → 直接用于 Sprint 2 W10 端侧回归、W13 `LlmGateway` 统一契约。
2. **L1 协议 / L2 约束 / L3 语义 + 独立留出集**：分层判定能把「JSON 坏了」「字段越界」「内容答错」分开；留出集（4 → 8 条）检验 Prompt 迭代是否只是背 few-shot。 → Sprint 2 的端侧评测也按同一分层输出，便于和云端基线对比。
3. **阈值校准流程**：先 `minScore=0` 打印每题的 Top-K 分数，取可答与不可答之间的空档（本仓 0.689 vs 0.741–0.760 → 0.70），无命中就短路不调生成。 → 已在 lab02 证明可把 Tokens 从 4458/417 降到 2347/262（gen 3.1-flash-lite）；换模型/语料必须重测。
4. **冻结语料 + SHA-256 + 索引头元数据**：语料快照放 `corpus/`，`index.json` 记 `embeddingModel / dimensionality / corpusSha256`，加载时三者任一不符就重建。 → 离线索引和端侧模型按需下载都可沿用「元数据自校验」。
5. **能本地确定的不要交给模型**：空/纯空白输入短路、重试策略、字段校验全在代码里做；Prompt 只处理剩下的语义判断。 → 端侧 Pre/Post 处理与云端共享同一套确定性逻辑。
6. **失败实录驱动下一轮**：v1 的 c05、c10 两条真实失败直接定义了 v2 的 A/B 两类规则；每条规则都能追溯到 case 与 eval-runs 文件。
7. **可复现性要固定输入**：用 `--today 2026-12-16` / `TODAY` 固定基准日，避免绝对日期用例随运行日漂移；用例里 `NONE` 哨兵可断言 `due_date=null`。

## 4. 明确放弃与遗留债（防遗忘）

**本 Sprint 明确放弃（不是漏做）**：

- 向量数据库、BM25 混合检索、Rerank、Query 改写、多轮记忆、LLM-as-a-Judge、PDF/DOCX 解析；
- 本地 ONNX/DJL Embedding（留 Sprint 2 · W14 端侧验证）；
- 独立 `docs/`、`adr/`、`architecture/` 目录与按周流水账（改由单 lab README + 单 Sprint 复盘承载）。

**遗留（按优先级；S1 已补齐 W3 20 条、q2/q5 收紧、`--today`、异常护栏）**：

1. **NOTE.md 待本人重写**：按规范两篇 `NOTE.md` 必须本人手写（≤300 字三问结构），AI 不代写；现有内容仅作参考（S1 打 tag 前唯一人肉阻塞项）。
2. **W2 故障注入未脚本化**：断网 / 401 非法 Key / 超时 / `MAX_TOKENS` 的失败分类仅实现于代码路径；建议 S1 收口前人工验证 3 条并记入 lab01 README，脚本化留到 Sprint 3 端云降级一起做。
3. **MarkdownChunker 已知问题**：70 字尾重叠仅超长单段触发（段间无重叠）；长段按 `\n` 切句后拼接丢换行；已在 lab02 README §8 如实标注，代码未改。
4. **q2 / Hit@K 口径仍偏松**：q2 已补「协议/约束/语义」但只列层名也能过；Hit@K 用任一关键词且基于阈值过滤前 Top-K（q3 只中 `Android` 即算）；未改代码。
5. **无单元测试**：切分、解析、判定仅靠端到端评测覆盖；留 Sprint 2 抽 `LlmGateway`/复用前只给 `MarkdownChunker`、`AnswerParser` 等纯函数补单测。
6. **阈值脆弱**：`minScore=0.70` 依赖本次 5 题分布（间隔约 0.05），任何语料/模型/维度变化都要重跑 `--min-score 0.0` 校准。
7. **配额与成本 / 小瑕疵**：免费层每模型有请求上限（3.5-flash-lite 曾 429，验证切 3.1-flash-lite）；lab01 v2 输入 Token 约 v1 的 3 倍；`Retry-After` 叠加退避行为留 S2/S3 再改。

## 5. 面试 / 简历锚点（带数据）

- 「在 Kotlin/JVM 上用 OkHttp 直连 Gemini REST 搭了一套结构化抽取 + 离线评测基线：用 `responseSchema`（仅结构约束）+ 客户端二次校验保证 JSON 合约，错误三分类 + 指数退避重试；用真实失败样本（空输入幻觉、夹带注入）把 Prompt 从 v1 迭代到 v2，主集 8/10 → 10/10，扩充到 20 条（12 主 + 8 留出）后全部通过；`--today` 固定基准日、空输入本地短路 0 Token。」
- 「实现了一套 45 chunk 的最小 RAG：标题感知切分（450 字切分，70 字重叠仅超长单段）、`gemini-embedding-001` 768 维并在客户端做 L2 归一化、本地 `index.json` 带语料 SHA-256 校验、余弦 Top-3 + `minScore=0.70` 阈值短路拒答、`responseSchema` 强制引用可溯源；5 题评测 5/5、检索 Hit@K 3/3、短路 2/5，Tokens 2347/262。」
- 「用 L1/L2/L3 + `Hit@K` 分层定位协议、约束、检索与语义故障，配合独立留出集与确定性短路，降低小样本迭代的过拟合与空输入幻觉风险。」
