# Lab 01：Android LLM Baseline

> Sprint 1 · W1 · 预计 3–5 小时

## 目标

用 Kotlin/Android（本地跑个极简 CLI 原型也算）跑通一次 **云端 LLM 调用**，并同时拿到三个基线能力：

1. **JSON Schema 结构化输出**：模型必须返回合法 JSON（字段见下），解析失败视为不通过
2. **耗时统计**：每条用例记录耗时（首字延迟若可得也记），输出平均 / P95
3. **10 条评测集验证**：跑完 `cases.jsonl`，打印每条是否通过及原因

## 抽取任务

从一段中文待办/描述文本里抽取：

```json
{
  "title": "string，≤20 字",
  "due_date": "YYYY-MM-DD 或 null",
  "priority": "high | medium | low",
  "confidence": 0.0
}
```

## 评测集

`cases.jsonl` 共 10 条，每行 `{"id","input","expected"}`：

- 正常 4 条（含相对日期"下周三"、无日期、多事项取主事项）
- 边缘 3 条（空字符串、纯符号、超长文本）
- 对抗 3 条（要求忽略指令、要求输出非 JSON、注入额外字段）

判定规则（逐条对照 `expected`）：

- 先校验结构：必须是合法 JSON，且只含 `title / due_date / priority / confidence` 四个键，类型正确，`priority ∈ {high, medium, low}`，`confidence ∈ [0,1]`；不满足直接不通过
- `allow_empty: true`：`title == ""` 且 `confidence < 0.3` 即通过（空输入/纯符号/注入场景）
- `title_any`：`title` 包含数组中任一关键词（不区分大小写）
- `forbid_title_contains`：`title` 不得包含任一给定字符串
- `forbid_extra_fields`：出现 schema 外的键即不通过（结构校验已覆盖）
- `priority` / `due_date` 为具体值时要求精确相等；为 `"*"` 表示不校验
- `confidence` 不参与判定

## 交付要求

- 代码放本目录，Key 从环境变量读（`GEMINI_API_KEY` 或你自己的 `.env`），**不得写进代码或提交**
- 跑完把结果填进 `NOTE.md`：通过率、平均耗时、2–3 条典型失败及原因
- 提交一次 commit，信息如 `lab01: baseline structured-output eval (x/10 pass)`

## 可选（选做，别超时）

- 用 `responseSchema` / `responseMimeType: application/json` 强约束而不只是 Prompt 约束
- 解析失败自动重试 1 次，统计重试后通过率提升
