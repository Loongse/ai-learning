# ai-learning

个人 AI 学习仓库。定位：**在职移动端 / Android 开发，每周 5–8 小时**，方向是 **A · 端侧 AI 应用开发**。平时写自动化测试是为了提效和给 AI 赋能，**不是测试岗**。

## 三条原则

1. **Code-First，单目录自包含**：每个实验目录 = 可运行代码 + 一份 ≤300 字的 `NOTE.md`（只记三件事：输入输出样例、实测性能数据、踩过的坑）。不再单独维护百科式笔记。
2. **应用先行，原理按需回补**：先做出能跑的东西；遇到 Token 截断、Attention 耗时、显存爆掉，再回头补对应原理。
3. **端侧优先**：护城河是 Android/Kotlin 工程能力，端侧推理从第 3–4 周就上真机，不等"学完基础"。

## 目录结构

```text
ai-learning/
├── README.md        # 总览 + 主题索引表
├── ROADMAP.md       # 3 个 Sprint 的里程碑与验收标准
├── labs/            # 核心产出：每个实验一个目录（代码 + NOTE.md）
├── projects/        # 2–3 个可复用于工作的完整 Android + AI 工程
├── weekly/          # 极简周报（产出链接 / 卡点 / 下周 1 个动作）
├── .env.example     # 本地环境变量样例（真实 .env 不入库）
└── .gitignore
```

## 主题索引

| 主题 | 去向（随产出回填） |
| :--- | :--- |
| LLM API / 结构化输出 | `labs/01-android-llm-baseline/` |
| 评测集与自动回归 | `labs/01-android-llm-baseline/cases.jsonl` |
| 端侧推理 / 量化 / 性能遥测 | Sprint 2：`projects/android-edge-assistant/` |
| RAG / 本地检索 | `labs/02-mini-rag/`（Sprint 1 W5，5 题 5/5）；本地检索 Sprint 3 |
| Agent / 工具调用 | Sprint 1 W7 + Sprint 3 |
| 端云路由 / 安全合规 | Sprint 3 |

> 索引表就是目录：新东西做出来了再登记，不做"先建空目录等填"。

## 规范

- **命名**：lab 用 `labs/NN-短横线主题/`（NN 两位数递增）；project 用 `projects/短横线主题/`；周报用 `weekly/2026-Wxx.md`。
- **NOTE.md 限 300 字**，三节固定：输入输出样例 / 实测性能数据 / 踩的坑。
- **依赖**：客户/服务端不硬编码 Key（放 `.env` 或请求头，从环境变量读）；**Android 客户端里严禁内置 API Key**，必须走 BFF 鉴权代理。
- **Prompt 即代码**：涉及模型的每个 lab 里放 `prompts/v1.txt`（迭代就建 `v2.txt`），不把 Prompt 硬编码在代码里，不在根目录另建 prompts 百科。
- **评测产物**：`./run-eval` 的原始结果写进 `eval-runs/`（已 ignore，不入库），只把结论填进 `NOTE.md`。
- **大文件不入库**：模型权重（`.task` / `.tflite` / `.gguf` / `.safetensors`）、数据集一律脚本下载或 `.gitignore`。

## 节奏

- 周初看 [ROADMAP.md](ROADMAP.md) 拿本周任务；周末在 `weekly/` 留 3 行复盘。
- **保底规则**：最忙的一周可以跳过复盘，但必须提交至少 1 个最小可运行 commit，保住惯性。
- **Timebox**：单个实验卡 2 小时就记录坑并跳过，不硬磕环境。
- **熔断线**：连续 2 周无产出，回到最近一个已验收里程碑重排，不补历史债。

## 当前状态

- [x] Sprint 0：结构瘦身、ROADMAP 重排（S1 W1–W5 / S2 W6–W15 / S3 W16–W24）、`labs/01-android-llm-baseline` 任务卡 + 10 条用例 + `prompts/v1.txt`
- [x] Sprint 1 · W1/W2/W4/W5：`labs/01-android-llm-baseline`（10 主 + 4 留出用例，Prompt v1→v2 10/10，空输入代码短路）+ `labs/02-mini-rag`（45 chunks，5 题 5/5，Hit@K 3/3，`minScore=0.70`）；交付说明见 `labs/02-mini-rag/SPRINT1_DELIVERY.md`
- [ ] Sprint 1 · W3：评测集扩到 20+ 条（现 10 主 + 4 留出 = 14）
