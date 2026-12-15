# NOTE — Lab 02

## 输入输出样例

问：`ROADMAP 中 Sprint 1 和 Sprint 2 的周次范围分别是多少？`
输出：`answered=true; answer="Sprint 1 的周次范围是 W1–W5 [C1]，Sprint 2 的周次范围是 W6–W15 [C3]。"; citations=[C1, C3]`

## 实测数据（2026-12-16 · gemini-embedding-001 768d + gemini-3.5-flash-lite）

- 语料 4 个文件 → 45 chunk（450 字 / 70 重叠），index.json 用 3 次 `batchEmbedContents`
- 5 题：Hit@K 3/3；`minScore=0.70` 时阈值短路 2/5；L1/L2/L3 100%，PASS 5/5
- 延迟（不含短路，n=3）：Avg 3003ms / P95 4363ms；Tokens in 2347 / out 269
- `minScore=0` 对照：同样 5/5，Avg 2180ms，Tokens in 4458 / out 389

## 踩过的坑

- `gemini-embedding-001` 返回 768 维向量范数只有 0.59，**必须客户端 L2 归一化**，否则阈值失真；`batchEmbedContents` 每个子项都要带 `"model":"models/gemini-embedding-001"`。
- 阈值 0.70 夹在可答题 top1（0.741–0.760）与不可答题 top1（0.628–0.689）之间，间隔仅约 0.05：换语料、换模型或换维度必须重新测分校准。
- q4（问 Milvus 版本 / GPU 显存）在阈值 0 时模型也能正确拒答；开阈值后直接 0ms 短路，省一次生成调用。
