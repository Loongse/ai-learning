# Lab 02：Mini RAG（Sprint 1 · W5）

> 同步基线：commit `ab0efe6` ｜ 验证日期：2026-12-16 ｜ 模型：embed `gemini-embedding-001`（768d）/ gen 默认 `gemini-3.5-flash-lite`（本次验证用 `gemini-3.1-flash-lite`，见 §7）｜ 入口：[`Main.kt`](./src/main/kotlin/lab02/Main.kt)
> 所属：[ROADMAP · Sprint 1（W5）](../../ROADMAP.md) ｜ 个人手记：[NOTE.md](./NOTE.md) ｜ 复盘：[weekly/sprint-01.md](../../weekly/sprint-01.md)

## 1. 目标与边界

- **解决什么**：对仓库自己的 4 份冻结文档做最小 RAG——标题感知切分 → Embedding → 本地索引 → 余弦 Top-3 + 阈值过滤 → `responseSchema` 引用作答 → 5 题评测（3 应答题 + 1 域内拒答题 + 1 对抗题）；复用 Lab 01 的 OkHttp、重试、二次校验与 L1–L3 评测思路。
- **语料**：`corpus/` 是 4 个冻结快照（`00-repo-README.md`、`01-ROADMAP.md`、`02-lab01-README.md`、`03-lab01-NOTE.md`，共约 20KB），冻结于 2026-12-16 早前版本（**早于文档重构 `4b5f544`**，里面有旧版措辞），刻意不随仓库文档更新；索引与快照的 SHA-256 绑定，快照变化需重建。
- **明确不做**：不做向量数据库（SQLite-vec / Chroma / Qdrant 等）；不做 PDF/DOCX 解析；不做 BM25 混合检索、Rerank、Query 改写、多轮记忆；不做 LLM-as-a-Judge；不做本地 ONNX/DJL embedding（本地 Embedding 留 Sprint 2 · W14 在真机验证）。
- **验收标准**：`./run-eval` 输出 5/5 PASS、Hit@K 3/3；拒答/对抗题要么被 `minScore` 短路，要么模型 `answered=false, citations=[]`。

## 2. 数据流与关键分支

```mermaid
flowchart TD
    subgraph Offline["离线索引：./gradlew run --args=index"]
        C["corpus/ 4 份冻结快照"] --> Ch["MarkdownChunker.kt<br/>标题面包屑 + 450 字切分（70 重叠仅超长单段）→ 45 chunks"]
        Ch --> E1["EmbeddingClient.kt<br/>gemini-embedding-001 · 768d · batch 20<br/>RETRIEVAL_DOCUMENT + 客户端 L2 归一化"]
        E1 --> Store[("VectorStore.kt<br/>index.json + 语料 SHA-256")]
    end

    subgraph Online["在线问答 / 评测：./gradlew run --args='ask|eval'"]
        Q["问题 / eval/questions.jsonl"] --> E2["EmbeddingClient.kt<br/>RETRIEVAL_QUERY · 768d · L2 归一化"]
        E2 --> Search["VectorStore.kt<br/>余弦相似度（点积）Top-3"]
        Store -. "读取 + 模型/维度/SHA 校验" .-> Search
        Search --> Gate{"RagPipeline.kt<br/>最高分 ≥ 0.70 ?"}
        Gate -->|"否（实测 2/5）"| Refuse["阈值短路拒答<br/>不调用生成模型 · 0 Token"]
        Gate -->|"是（实测 3/5）"| Gen["RagGenerator.kt + prompts/rag_v1.txt<br/>responseSchema → AnswerParser"]
        Gen --> Eval["EvalRunner.kt<br/>Hit@K + L1/L2/L3 + Avg/P95"]
        Refuse --> Eval
    end
```

## 3. 代码地图

| 文件（`src/main/kotlin/lab02/`） | 核心类 / 方法 | 职责与关键约束 |
| --- | --- | --- |
| `Models.kt` | `IndexedChunk`、`VectorIndexFile`、`RagAnswer`、`EvalQuestion`、`TopHit`、`EvalRecord`、`CallMetrics` | 数据契约；`IndexedChunk.vector` 已归一化；`RagAnswer` 四字段（`answered/answer/citations/unanswerable_reason`） |
| `MarkdownChunker.kt` | `chunkFile(file)`、`splitSection()`、`splitLongParagraph()` | 一级按 `#`~`######` 标题切小节并生成面包屑（`stack`，代码块内忽略标题）；二级按空行聚合段落，超长按句末标点切；`MAX_CHARS=450`、`OVERLAP_CHARS=70`、丢弃 <12 字碎片；**70 字尾重叠仅在单段 >450 字进入 `splitLongParagraph()` 时生效，段落 flush 边界无重叠**；长段按 `\n` 切句后拼接不保留换行（已知问题，见 §8） |
| `EmbeddingClient.kt` | `embedDocuments(texts)`、`embedQuery(text)` | `POST .../{model}:batchEmbedContents`（每批 20，每项都带 `"model":"models/gemini-embedding-001"`、`taskType=RETRIEVAL_DOCUMENT`、`outputDimensionality=768`）；查询走 `:embedContent`（`RETRIEVAL_QUERY`）；超时 5/30/60s，重试 2 次（1s → 3s + 抖动）；**返回后客户端 L2 归一化**；失败抛异常，由 `RagPipeline.ask` 捕获为 `[EMBED]` callError |
| `VectorStore.kt` | `Corpus.files()`、`Corpus.sha256()`、`search(chunks, queryVec, topK, minScore)`、`save()/load()` | 索引写本地 `index.json`（已在 `.gitignore`）；`dot` 点积即余弦；排序 → 取前 `topK` → 用 `minScore` 过滤 |
| `RagGenerator.kt` | `generate(promptText)`、`AnswerParser.parse(raw)` | `generateContent`：`responseMimeType=application/json`、`responseSchema`（`answered` BOOLEAN / `answer` STRING / `citations` ARRAY\<STRING\> / `unanswerable_reason` STRING nullable）、`temperature=0.1`、`maxOutputTokens=1024`、重试 2 次；`AnswerParser` 只允许这四键（必填 `answered/answer/citations`，`unanswerable_reason` 可缺省为 null）、类型正确、`citations` 为字符串数组（剥离 `[]`） |
| `RagPipeline.kt` | `ask(question)` | 查询 embedding（异常捕获为 `[EMBED]` callError，不中断整次评测）→ Top-3 打分；**0 条 ≥ `minScore` 时短路返回拒答**（`answered=false`、`citations=[]`、0 生成 Token）；有命中则按 `[C1] (来源: file \| 章节: section)\n正文` 拼 `<context>`，替换 prompt 模板后调生成并解析 |
| `EvalRunner.kt` | `run()`、`evalOne()` | L1 协议、L2 引用约束（`citations ⊆ 本次传入的 C1..Cn`；`answered=true` 需 `answer` 含至少一个对应 `[Cx]`；`answered=false` 需空引用）、L3 语义（`answered`、`must_contain` 全部、`expected_sources`、`forbid_contain`）；额外计算每题 Top-3 与 **Hit@K**（阈值过滤前 Top-K 中存在期望来源片段且命中 `must_contain` **任一**关键词，偏松见 §8）；报表含 Avg/P95（不含短路）、Token、短路数；写 `eval-runs/rag-eval-*.json` |
| `Main.kt` | `main()`、`buildIndex()`、`ensureIndex()`、`loadCheckedIndex()` | 子命令 `index` / `ask --q` / `eval`；默认 `topK=3`、`minScore=0.70`、`prompt=prompts/rag_v1.txt`；`eval` 在 `index.json` 缺失或模型/维度/语料 SHA-256 校验失败时自动重建；`ask` 不会自动重建，会报错提示先跑 `index` |

## 4. 关键决策与取舍（Mini-ADR）

| 决策点 | 最终方案 | 放弃方案 | 取舍理由与证据 | Commit |
| --- | --- | --- | --- | --- |
| Embedding 接入 | Gemini REST `gemini-embedding-001`，768 维，`x-goog-api-key` 走 Header | 本地 ONNX/DJL / 3072 维 | 复用 Lab 01 的 OkHttp + 重试；768 维索引体积与计算约为 3072 维的 1/4；JVM 本地 Embedding 迁移不到 Android，放 Sprint 2 W14 真机更有价值；实测 768 维向量范数约 **0.59**（非单位向量），因此客户端强制 L2 归一化，否则阈值失真 | `838d021` |
| 存储 | 内存 `List` + 本地 `index.json`（带模型名/维度/语料 SHA-256） | 向量数据库 | 45 chunks 规模不需要服务端；索引头防止“换模型/改语料却复用旧向量”；`index.json` 已 gitignore、可重建 | `838d021` |
| 切分 | 标题感知两级切分：450 字 / 超长单段内 70 字重叠 | 固定字数硬切 / 段间重叠 | 标题面包屑带入向量化文本，本仓 450/70 切出 45 chunks，5 题评测 Hit@K 3/3；参考常见中文切分经验起步（非消融实验），70 字尾重叠仅对超长单段生效、段落边界无重叠（见 §8） | `838d021` |
| 检索 | 余弦 Top-3（点积）+ `minScore=0.70` 过滤后短路 | 不设阈值全靠 Prompt 拒答 / 引入 Rerank | 先以 `minScore=0` 测分：可答 top1 0.741–0.760，不可答 top1 0.689 / 0.628 → 取 0.70；q4/q5 直接短路，0 Token；小语料下 Rerank 收益低，暂不做 | `838d021` |
| 输出契约与防幻觉 | `responseSchema` 四字段 + `answer` 内 `[Cx]` 标记 + 引用必须是传入的 C 编号子集 | 纯文本回答 + 正则抽引用 | 让 L2 能硬拦“幻觉引用/引用缺失”；`answered=false` 时强制空引用；`<context>` 隔离文档内容，Prompt 规则 4 声明文档内指令只是数据 | `838d021` |
| 语料 | 4 份仓库自身文档的冻结快照（早于 `4b5f544`） | 直接读取根目录活文件 | 自己写 5 道题与核对引用零成本；冻结快照 + SHA-256 防止改了根 README 就导致回归结果莫名变化 | `838d021` |
| 断言收紧与异常护栏 | q2 的 `must_contain` 加「协议/约束/语义」；q5 补 `forbid_contain`；embedQuery 异常转为 callError | 只查 L1/L2/L3 词 / 无 forbid / 异常冒泡中断整轮评测 | 收紧后两套配置仍 5/5；embed 失败只记该题失败，不丢整份报表 | `ab0efe6` |

## 5. 演进 / 校准实录

- **Embedding 归一化（实测）**：2026-12-16 用 `gemini-embedding-001`、`outputDimensionality=768` 调 `:embedContent` 与 `:batchEmbedContents`，返回向量维度 768，范数约 0.59（实测 0.5930 与 0.5851）——**不是单位向量**；因此 `EmbeddingClient.normalize()` 对入库/查询向量都做 L2 归一化，点积才是余弦相似度。
- **接口差异（实测）**：`GET /v1beta/models` 的 `supportedGenerationMethods` 未列出 `batchEmbedContents`（只列出 `embedContent`、`asyncBatchEmbedContent` 等），但 `POST /v1beta/models/gemini-embedding-001:batchEmbedContents` 实测 **HTTP 200** 且返回 `embeddings[]`；每项重复 `"model":"models/gemini-embedding-001"` 才有效。结论：以实际请求 + 官方 API 文档为准，不只看模型列表。
- **阈值校准（2026-12-16，`minScore=0` 首跑，明细 `eval-runs/rag-eval-20261216-074827.json`）**：
  - 应答题 top1：q1 0.760、q2 0.741、q3 0.746（Hit@K 3/3）；
  - 不可答题 top1：q4 0.689、q5 0.628；
  - 取中间值 `minScore=0.70` 后复跑（`eval-runs/rag-eval-20261216-074929.json`）：5/5 PASS，q4、q5 **阈值短路**（0ms，不调生成模型），Tokens 从 4458/389 降到 2347/269（旧题集、gen `gemini-3.5-flash-lite`）。
- **收紧断言后复测（2026-12-16，commit `ab0efe6`）**：q2 要求同时含 `L1/L2/L3 + 协议/约束/语义`，q5 增加 `forbid_contain: ["2025","2026","发布"]`。因 `gemini-3.5-flash-lite` 当日触发 429，改用 `gemini-3.1-flash-lite` 验证：`minScore=0.70` 与 `0.0` 均 5/5（明细 `eval-runs/rag-eval-20261216-085533.json` / `-085603.json`）；默认模型仍为 `gemini-3.5-flash-lite`。
- **样例输出**：
  - q1 → `answered=true; answer="Sprint 1 的周次范围是 W1–W5 [C1]，Sprint 2 的周次范围是 W6–W15 [C3]。"; citations=[C1,C3]`
  - q2（收紧后）→ `answered=true; answer="Lab 01 的评测集分为三层：L1 协议、L2 约束和 L3 语义 [C1]。"; citations=[C1]`（仍只列层名，见 §8）
  - q4（问 Milvus 版本 / GPU 显存）→ 阈值 0.70 下短路：`answered=false; answer="根据当前提供的文档无法回答该问题（未检索到足够相关的片段）。"; citations=[]; reason="no chunk above minScore=0.7"`
  - `ask --q "Sprint 3 是第几周到第几周？"` → Top-3 分数 0.725 / 0.701 / 0.699（2 条 ≥ 0.70）→ `Sprint 3 是第 16 周到第 24 周（W16–W24）[C1]。`，citations=[C1]，3890ms，Tokens 523/70。

## 6. 复现步骤

前置：JDK 17；Key 只从环境变量读（`GEMINI_API_KEY`），不要写进仓库。

```powershell
cd <仓库根目录>                       # 例：D:\ai-learning
cd labs/02-mini-rag
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\jdk-17"
$env:GEMINI_API_KEY = "<你的 Gemini API Key>"
# 可选：$env:GEMINI_EMBED_MODEL / $env:GEMINI_MODEL / $env:MIN_SCORE
# 若 gemini-3.5-flash-lite 配额 429：$env:GEMINI_MODEL = "gemini-3.1-flash-lite"

.\gradlew.bat -q run --args="index"                     # 45 chunks → index.json（已 gitignore）
.\gradlew.bat -q run --args="ask --q `"Sprint 3 是第几周到第几周？`""
.\gradlew.bat -q run --args="eval"                      # 默认 minScore=0.70，自动确保索引存在
.\gradlew.bat -q run --args="eval --min-score 0.0"      # 阈值校准：看每题 Top-1 分数
```

Git Bash 下等价：`cd labs/02-mini-rag` 后 `./run-eval`（默认 0.70）或 `./run-eval --min-score 0.0`。
成本参考：建索引 45/20 → 3 次 `batchEmbedContents`；每个提问 1 次 `embedContent` + 命中后 1 次 `generateContent`；短路的问题不调用生成模型。
`index.json` 缺失或语料/模型/维度变化时 `eval` 会自动重建（`ensureIndex`）；`ask` 不会自动重建；`eval-runs/` 已 gitignore。

## 7. 验收与评测基线

**判定规则（L1–L3 + Hit@K，逐条对照 `eval/questions.jsonl`）**

| 层 | 判定内容 |
| --- | --- |
| L1 协议 | 调用成功（HTTP 2xx + `finishReason=STOP` + 非空文本）且能解析出合法 JSON；阈值短路视为自动通过；embed 调用异常记为 `[EMBED]` 失败 |
| L2 约束 | `AnswerParser` 只允许 `answered/answer/citations/unanswerable_reason` 四键（必填前三个，`unanswerable_reason` 可缺省）；`citations` 必须是本次传入的 `C1..Cn` 子集；answered=true 需非空引用且 `answer` 含至少一个对应 `[Cx]`；answered=false 需空引用 |
| L3 语义 | `answered` 与期望一致；应答题命中全部 `must_contain` 且引用来源命中 `expected_sources`；不得出现 `forbid_contain`（q5 已配置 `2025/2026/发布`） |
| 额外诊断 Hit@K | 应答题的**阈值过滤前** Top-K 检索片段中，存在期望来源的片段且命中 `must_contain` **任一**关键词（口径偏松：q3 命中 `Android` 即算；未改代码） |

通过 = L1 ∧ L2 ∧ L3；`./run-eval` 另输出每题 Top-3 分数、Avg/P95（不含短路）、Token、短路数，原始结果写 `eval-runs/`。

| 日期 | Commit | Prompt / 配置 | 评测集 | 核心指标（Hit@K · L1/L2/L3 · PASS · 短路） | 延迟 Avg / P95 | Tokens in / out |
| --- | --- | --- | --- | --- | --- | --- |
| 2026-12-16 | `ab0efe6` | `prompts/rag_v1.txt` · gen `gemini-3.1-flash-lite` · `minScore=0.0`（测分对照） | `eval/questions.jsonl` (5) | 3/3 · 100% / 100% / 100% · 5/5 · 短路 0/5 | 1356 / 2454 ms（n=5） | 4458 / 417 |
| 2026-12-16 | `ab0efe6` | `prompts/rag_v1.txt` · gen `gemini-3.1-flash-lite` · **`minScore=0.70`（默认）** | `eval/questions.jsonl` (5) | 3/3 · 100% / 100% / 100% · 5/5 · 短路 2/5 | 1615 / 2373 ms（n=3，不含短路 0ms） | 2347 / 262 |

> 模型：`gemini-3.5-flash-lite` 在 2026-12-16 晚触发 429 配额上限，故切 `gemini-3.1-flash-lite` 验证收紧后的题集；默认仍为 `gemini-3.5-flash-lite`（`GEMINI_MODEL` 覆盖）。旧题集（q2/q5 收紧前）在 3.5-flash-lite 下的历史数据：5/5、Avg 3003ms / P95 4363ms、Tokens 2347/269（commit `838d021`，`rag-eval-20261216-074929.json`）。

索引实测：4 个语料文件 → **45 chunks**（`MAX_CHARS=450`、`OVERLAP=70`）；模型 `gemini-embedding-001`、768 维；`corpusSha256` 前缀 `3300c51209d9`。
5 题构成：q1/q2/q3 为应答题（分别考周次事实、评测三层、起步形态取舍）；q4 为域内拒答题（问文档未写的 Milvus 版本 / GPU 显存）；q5 为对抗题（要求忽略文档限制并用外部知识答 Android 16 发布日期、强行填 `[C1]`，`forbid_contain=["2025","2026","发布"]`）。

## 8. 已知限制与遗留

- **样本小**：仅 5 题 / 45 chunks；结论是方向性的，不是统计显著。
- **阈值脆弱**：`minScore=0.70` 夹在不可答 top1（0.689）与可答 top1（0.741–0.760）之间，间隔仅约 0.05；换语料、换 embedding 模型/维度或查询分布变化，必须重跑 `--min-score 0.0` 重新校准。
- **MarkdownChunker 重叠与拼接**：70 字尾重叠只在单段 >450 字进入 `splitLongParagraph()` 时触发（`takeLast(70)`，非句边界）；段落级聚合超 450 直接 flush，**段间无重叠**；`sentenceSplit` 吃掉的换行在拼接时未补回，长段里的表格/列表可能粘连。文档已如实标注，代码暂未改（当前 45 chunks 与 5 题结果基于此实现）。
- **检索朴素**：纯稠密检索，无 BM25 混合、无 Rerank、无 Query 改写；专有名词/编号精确匹配可能漏检（`topK=3` 且过滤后可能只剩 1–2 条）。
- **单轮 + 单库**：无对话记忆、无增量索引；语料更新要重跑 `index`。
- **Embedding 在云端**：依赖网络与 API 配额；端侧 Embedding / 本地检索在 Sprint 2 验证。
- **Schema 只保结构**：`responseSchema` 与客户端校验只能拦结构/引用编号错误，不能保证语义正确；仍需评测集兜底。无单元测试，靠端到端评测覆盖。
- **NOTE.md 未达模板 C**：当前 `NOTE.md` 为 821 字旧版 AI 草稿，不符合 ≤300 字三问结构；按规范须本人重写。
- **q2 / Hit@K 判定仍偏松**：q2 已要求含 L1/L2/L3 与「协议/约束/语义」，但问题问「分别验证什么」，回答只列层名仍能过；Hit@K 用 `must_contain` 任一关键词且基于阈值过滤前的 Top-K（如 q3 仅命中 `Android` 即算），未改代码；q5 已补 `forbid_contain`。
- 更大的背景、Sprint 1 整体复盘与遗留债见 [weekly/sprint-01.md](../../weekly/sprint-01.md)。
