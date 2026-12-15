# Lab 02：Mini RAG（Sprint 1 · W5）

> 切分 + Embedding + 检索 + 引用，对仓库自己的 4 份文档回答 5 个问题（3 应答题 + 1 域内拒答题 + 1 对抗题）。
> 复用 Lab 01 的思路：纯 Kotlin/JVM CLI、OkHttp 直连 REST、`responseSchema` + 客户端二次校验、`x-goog-api-key` 走 Header、不引入向量数据库。

## 架构

```text
corpus/*.md
  └─ MarkdownChunker（标题面包屑 + 段落/句子切分，450 字 / 70 字重叠）
       └─ EmbeddingClient(embedDocuments, RETRIEVAL_DOCUMENT, 768d)  ──→  index.json（向量已 L2 归一化）

问题 ─→ EmbeddingClient(embedQuery, RETRIEVAL_QUERY, 768d)
      ─→ VectorStore 余弦 Top-3（点积）+ minScore=0.70 过滤
            ├─ 无命中 → 直接短路拒答（不调用生成模型）
            └─ 有命中 → 拼 <context> [C1..Cn] → RagGenerator(responseSchema) → AnswerParser
                          └─ citations 必须是本次传入的 Cx 子集（客户端 L2 硬校验）
```

## 目录

```text
labs/02-mini-rag/
├── corpus/                      # 冻结快照（README / ROADMAP / lab01 README / lab01 NOTE）
├── prompts/rag_v1.txt           # 问答 Prompt（只依据 <context>，拒答 + 引用 + 抗注入）
├── eval/questions.jsonl         # 5 道评测题 + 期望断言
├── src/main/kotlin/lab02/
│   ├── Models.kt                # IndexedChunk / VectorIndexFile / RagAnswer / EvalQuestion / EvalRecord
│   ├── MarkdownChunker.kt       # 标题感知两级切分
│   ├── EmbeddingClient.kt       # batchEmbedContents / embedContent + 重试 + L2 归一化
│   ├── VectorStore.kt           # index.json 读写、语料 SHA-256、余弦 Top-K
│   ├── RagGenerator.kt          # generateContent + responseSchema + AnswerParser
│   ├── RagPipeline.kt           # 检索 → 阈值短路 → 拼 context → 生成 → 解析
│   ├── EvalRunner.kt            # Hit@K / L1-L2-L3 / 延迟 / Token / 失败明细
│   └── Main.kt                  # index | ask --q "..." | eval
├── run-eval                     # ./run-eval [--min-score 0.70] [...]
├── NOTE.md                      # ≤300 字：样例 / 实测 / 坑
└── SPRINT1_DELIVERY.md          # Sprint 1 交付说明（架构 + 数据 + 限制）
```

## 运行

```bash
export GEMINI_API_KEY=...        # 不写进代码/仓库（也可放本地 .env）
# 可选：GEMINI_EMBED_MODEL=gemini-embedding-001（默认）  GEMINI_MODEL=gemini-3.5-flash-lite（默认）

# 1) 建索引（45 chunks，写入 index.json，已 gitignore；语料/模型变更会自动重建）
./gradlew -q run --args="index"

# 2) 单问（打印 Top-K 分数、是否阈值短路、回答与引用）
./gradlew -q run --args="ask --q \"为什么 W1 起步选纯 Kotlin/JVM Gradle CLI？\""

# 3) 评测（自动确保索引存在）
./run-eval
```

调用次数参考：建索引 3 次 batch + 每个问题 1 次查询 embedding + 命中后 1 次生成；阈值短路的问题不调用生成。

## 评测判定（沿用 Lab 01 的 L1–L3）

| 层 | 判定内容 |
| --- | --- |
| L1 协议 | HTTP 200、`finishReason=STOP`、输出是合法 JSON（阈值短路视为自动通过） |
| L2 约束 | 恰好 `answered/answer/citations/unanswerable_reason` 四个字段；`citations` 必须是本次传入的 `C1..Cn` 子集；answered=true 需非空引用且正文含 `[Cx]`；answered=false 需空引用 |
| L3 语义 | `answered` 与期望一致；应答题命中 `must_contain` 关键词且引用来源命中 `expected_sources`；不得出现 `forbid_contain` |
| 额外诊断 | **Retrieval Hit@K**：Top-K 里是否检出了期望来源且含核心关键词（区分"检错了"还是"答错了"）；每题打印 Top-3 chunkId 与分数 |

## 本次结果（2026-12-16）

| 配置 | Hit@K | 阈值短路 | L1/L2/L3 | PASS | 延迟 Avg / P95 | Tokens in/out |
| --- | --- | --- | --- | --- | --- | --- |
| minScore=0.0（测分） | 3/3 | 0/5 | 100% / 100% / 100% | 5/5 | 2180 / 4067 ms | 4458 / 389 |
| **minScore=0.70（默认）** | 3/3 | 2/5 | 100% / 100% / 100% | 5/5 | 3003 / 4363 ms | 2347 / 269 |

分数分布：可答题 top1 = 0.741 / 0.746 / 0.760；不可答与对抗题 top1 = 0.689 / 0.628 → 阈值取 0.70。
详细数据与限制见 `SPRINT1_DELIVERY.md`。

## 明确不做（本阶段）

向量数据库、PDF/DOCX 解析、BM25 混合检索、Rerank、Query 改写、多轮记忆、LLM-as-a-Judge。
