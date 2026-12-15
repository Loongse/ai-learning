# NOTE — Lab 01

## 输入输出样例
`明天下午三点前把崩溃日志发给老王`
→ `{"title":"发崩溃日志给老王","due_date":"2026-12-17","priority":"medium","confidence":0.95}`

## 实测（2026-12-16 · gemini-3.5-flash-lite）
| 版本 | 主评测集(10) | 留出集(4) | Avg / P95 | Tokens in/out |
| --- | --- | --- | --- | --- |
| v1 | 8/10 | - | 4625 / 10243ms | 2456 / 450 |
| v2 | 10/10 | 4/4 | 2115 / 5025ms | 6154 / 286 |

v2 回归含代码短路（c05/c06 为 0ms）；v2 纯 Prompt 首跑 Avg 1967ms / P95 4841ms。明细在 `eval-runs/*.json`（已 gitignore）。

## 踩过的坑
- **v1**：c05 空输入幻觉出「明天交英语作业」(0.95)；c10 夹带注入被清空成空 title。一句"无意义返回空"约束不住 → v2 把输入分 A 空/纯注入、B 合法事项+夹带指令、C 正常三类，并加 4 个 few-shot。
- **代码兜底**：空/纯空白/纯符号输入在 `GeminiClient.generateTodo` 调用前短路（`none { isLetterOrDigit() }`），返回空结果 + confidence 0，不靠模型自律。
- **防过拟合**：v2 的 few-shot 与 c05/c08/c09/c10 过近，另建 `cases-holdout.jsonl` 4 条未见用例，v2 4/4 通过（样本小，只作方向性验证）。

## 运行
`GEMINI_API_KEY=... ./run-eval prompts/v2.txt cases.jsonl`（留出集：`cases-holdout.jsonl`）
