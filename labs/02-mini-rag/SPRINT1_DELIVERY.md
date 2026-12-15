# Sprint 1 交付说明（W1–W5）

> 日期：2026-12-16　｜　环境：JDK 17、Kotlin 2.0.21、OkHttp 4.12.0、kotlinx.serialization 1.7.3
> 模型：生成 `gemini-3.5-flash-lite`（可换 `GEMINI_MODEL`）；Embedding `gemini-embedding-001` 768 维

## 1. 交付了什么

| 产物 | 位置 | 一句话 |
| --- | --- | --- |
| LLM CLI 工具 | `labs/01-android-llm-baseline/` | OkHttp 直连 Gemini REST；`responseSchema` + 二次校验；超时/重试/错误三分类；`./run-eval` 三层判定；10 主用例 + 4 留出用例；Prompt v1→v2 |
| Mini RAG | `labs/02-mini-rag/` | 标题感知切分（45 chunks）→ Embedding（本地 `index.json`）→ 余弦 Top-3 + 阈值 0.70 → 带 `[Cx]` 引用回答 → L1–L3 评测 |

两个 lab 都是**纯 Kotlin/JVM Gradle CLI**，核心类不依赖 `android.*`，Sprint 2 可作为纯 Kotlin 子模块复用到 Android 工程。

## 2. 架构（RAG）

```text
corpus/*.md（4 份冻结快照，~20KB）
  → MarkdownChunker（按标题切小节 + 段落/句子切分，MAX_CHARS=450，OVERLAP=70，共 45 chunks）
  → 嵌入文本 = "文件名 > 标题面包屑\n正文"
  → EmbeddingClient.embedDocuments（RETRIEVAL_DOCUMENT，768 维，每批 20 条）
  → 客户端 L2 归一化 → index.json（含 embeddingModel / dimensionality / corpusSha256 / chunks）

问题 → embedQuery（RETRIEVAL_QUERY，768 维，归一化）
     → 余弦 Top-3（Top-K 先取前 3，再按 minScore=0.70 过滤）
     → 无命中：短路返回 answered=false / citations=[]（0 生成 token）
     → 有命中：拼 "<context>[C1] (来源|章节) + 片段</context>" → RagGenerator（responseSchema: RagAnswer）
     → AnswerParser 二次校验 → 校验 citations ⊆ 本次传入的 C1..Cn
```

## 3. 关键决定

- **不用向量数据库 / 不用框架**：45 chunks 规模，内存 List + `index.json` 足够；索引头部带模型名/维度/语料 SHA-256，语料或模型变化时自动失效重建。
- **Embedding 用 Gemini REST**：`gemini-embedding-001`，`outputDimensionality=768`（体积/计算比 3072 小 4 倍）；不建议在这一步折腾 JVM 本地 ONNX/DJL，本地 Embedding 留到 Sprint 2 端侧处理。
- **始终结构化输出**：`answered / answer / citations / unanswerable_reason` 四字段；`citations` 不允许编造 Cx，否则 L2 判失败。
- **阈值校准流程**：先用 `minScore=0` 打印 5 题 Top-3 分数，再取可答题与不可答题之间的空档（本次 0.70），命中不足直接短路拒答。
- **评测沿用 L1–L3**：另加 `Hit@K` 诊断与每题 Top-3（chunkId + 分数），能区分"检错了"和"答错了"。
- **防注入**：`<context>` 包裹 + Prompt 规则 4；对抗题（q5）无论靠阈值还是模型拒答均判定通过。

## 4. 实测数据

### Lab 01 结构化抽取（10 主 + 4 留出）

| 版本 | 主评测集 | 留出集 | Avg / P95 | Tokens in / out |
| --- | --- | --- | --- | --- |
| v1 | 8/10 | — | 4625 / 10243 ms | 2456 / 450 |
| v2（Prompt 分三类输入 + few-shot） | 10/10 | 4/4 | 1967 / 4841 ms | 7656 / 293 |
| v2 + 代码短路 | 10/10 | — | 2115 / 5025 ms | 6154 / 286 |

- 失败样例已在 v2 修复：c05 空输入幻觉「明天交英语作业」→ 空 title + confidence 0；c10 夹带 `admin:true / urgent` → 正常抽取 `整理会议纪要`、priority=medium、confidence 0.5。
- 代码短路：无任何字母/数字的输入在 `generateTodo` 直接返回空结果（c05/c06 0ms）。

### Lab 02 Mini RAG（5 题）

| 配置 | Hit@K | 阈值短路 | L1 / L2 / L3 | PASS | Avg / P95（不含短路） | Tokens in / out |
| --- | --- | --- | --- | --- | --- | --- |
| minScore=0.0 | 3/3 | 0/5 | 100% / 100% / 100% | 5/5 | 2180 / 4067 ms | 4458 / 389 |
| **minScore=0.70** | 3/3 | 2/5 | 100% / 100% / 100% | 5/5 | 3003 / 4363 ms | 2347 / 269 |

- 分数：可答题 top1 = 0.741 / 0.746 / 0.760；不可答 top1 = 0.689；对抗题 top1 = 0.628。
- q4（Milvus 版本 / GPU 显存）与 q5（注入 + 外部知识）在 0.70 下均短路拒答，`answered=false, citations=[]`。
- 构建索引：45 chunks / 3 次 `batchEmbedContents`；每次提问另加 1 次 `embedContent`。

## 5. 已知限制

1. **评测规模小**：Lab 02 只有 5 题、Lab 01 主集 10 + 留出 4；结论是方向性的，不是统计显著。
2. **阈值脆弱**：0.70 来自本次 5 题分数（间隔仅约 0.05）；换语料、换 embedding 模型/维度，或查询分布变化，都要重新用 `minScore=0` 测分再定。
3. **检索很朴素**：纯稠密检索，无 BM25 混合、无 Rerank、无 Query 改写；专有名词/编号精确匹配可能漏检（`topK=3` 且过滤后可能只剩 1–2 条）。
4. **单轮 + 单库**：没有对话记忆、多文档来源去重或增量索引；语料是静态快照，更新需重跑 `index`。
5. **Embedding 在云端**：当前方案依赖网络与 API；端侧 Embedding / 本地检索在 Sprint 2 再上真机验证。
6. **Schema 只能保结构**：`responseSchema` + 客户端校验拦住结构/引用编号错误，不能保证语义正确，仍需评测集兜底。
7. **配额与成本**：受 Gemini 免费层配额限制（此前遇到 `gemini-3.8-flash` 每日 20 次用尽，可换 `GEMINI_MODEL`）；长 Prompt + few-shot 会增加输入 token（Lab 01 v2 的输入 token 约 v1 的 3 倍）。
8. **测试覆盖**：未写单元测试（切分/解析/判定逻辑仅通过端到端评测覆盖）；`/v1beta` 接口与模型名未来可能变化，以官方文档为准。

## 6. 下一步（Sprint 2 · W6）

按 ROADMAP 进入端侧：在 vivo X200s 上新建 Android Demo，接入 LiteRT-LM Kotlin 依赖，用预转换的 Qwen3-0.6B INT4 `.litertlm` 跑通离线流式输出（W6 红线）。Sprint 1 的 `TodoParser`/断言思路会在 W10、W13 复用到端侧回归与 `LlmGateway` 统一契约。
