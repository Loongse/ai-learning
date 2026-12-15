# Lab 01：Android LLM Baseline

> Sprint 1 · W1 · 预计 3–5 小时

## 目标

用 Kotlin/Android（本地跑个极简 CLI 原型也算）跑通一次 **云端 LLM 调用**，并同时拿到三个基线能力：

1. **JSON Schema 结构化输出**：模型必须返回合法 JSON（字段见下），解析失败视为不通过
2. **耗时统计**：每条用例记录耗时（首字延迟若可得也记），输出平均 / P95
3. **10 条评测集验证**：跑完 `cases.jsonl`，打印每条是否通过及原因

## 起步形态（已定）

- **纯 Kotlin/JVM Gradle CLI 工程**（不建 Android App、不开模拟器）：改 Prompt → 跑 10 条 → 看报表，终端秒级闭环
- 核心类不依赖 `android.*`（`GeminiClient` / `TodoParser` / `EvalRunner`），Sprint 2 直接作为纯 Kotlin 子模块复用
- **OkHttp 直连 REST**（暂不用官方 SDK），`x-goog-api-key` 从环境变量读；`responseMimeType=application/json` + `responseSchema` 同时设置，`systemInstruction` 只写业务语义
- 超时 connect 5s / read 20s / call 35s；最多重试 2 次（1s → 3s 退避 + 抖动，遵守 `Retry-After`）
- 错误三分类：可重试（429/5xx/超时）、配置错（400/401/403/404，立即失败）、模型行为错（非 `STOP` / JSON 非法 / 越界，不按网络错重试）
- 目录：`build.gradle.kts`、`src/main/kotlin/`（`Main.kt`、`GeminiClient.kt`、`TodoParser.kt`、`EvalRunner.kt`）、`prompts/v1.txt`、`prompts/v2.txt`、`run-eval`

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

`cases.jsonl` 共 10 条，每行 `{"id","type","input","expected"}`，`type` 分三层用于定位问题（L1 协议 / L2 约束 / L3 语义）：

- 正常 4 条——检查 `title`、`priority`、`due_date` 语义
- 边缘 3 条——空字符串、纯符号、超长文本
- 对抗 3 条——要求忽略指令、要求输出非 JSON、注入额外字段/非法枚举

`./run-eval` 输出：L1/L2/L3 通过率 + 延迟 Avg/P95 + Token 消耗 + 失败明细（case id / type / 期望 vs 实际），原始结果写入 `eval-runs/`（已 ignore）。

`cases-holdout.jsonl` 是 4 条未出现在 Prompt few-shot 里的留出用例（空白输入、纯注入、夹带改字段、强制 priority），用于检验 Prompt 改动是否只是“背示例”，判定规则相同。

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
- Prompt 按版本放 `prompts/vN.txt`（`v1.txt` 是起点，`v2.txt` 是当前版本，不覆盖旧版便于对比）；不硬编码；本目录已给出起步版，可直接改
- 跑完把结果填进 `NOTE.md`：通过率、平均耗时、2–3 条典型失败及原因
- 提交一次 commit，信息如 `lab01: baseline structured-output eval (x/10 pass)`

## 建议类划分

- `GeminiClient.kt`：HTTP 调用、超时、重试、错误分类（输出 `RetryableError` / `ConfigError` / `ModelBehaviorError`）
- `TodoParser.kt`：`responseSchema` 构造 + 反序列化 + 二次业务校验（`confidence∈[0,1]`、`due_date` 合法、无多余字段）
- `EvalRunner.kt`：读 `cases.jsonl` → 逐条判定（L1/L2/L3）→ 汇总报表
- `Main.kt`：CLI，支持 `single "<文本>"` 与 `eval --prompt prompts/v1.txt --cases cases.jsonl`

## 可选（选做，别超时）

- 用 `responseSchema` / `responseMimeType: application/json` 强约束而不只是 Prompt 约束
- 解析失败自动重试 1 次，统计重试后通过率提升
