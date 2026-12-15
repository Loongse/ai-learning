# 24 周 AI 学习路线（Roadmap）

> 定位：在职 Android/Kotlin 工程师，每周投入约 5–8 小时（工作日晚上 + 周末半天）。
> 目标：能独立解释 LLM 原理、用 AI 编程工具提效、做出 RAG / Agent 小应用，并了解端侧 AI 在 Android 上的落地方式。
> 节奏：每周至少 1 个可见产出（笔记 / 可运行代码 / 复盘），允许慢，不允许空周。

## 阶段总览

| 阶段 | 周次 | 主题 | 里程碑产出 |
| --- | --- | --- | --- |
| 一 | 第 1–6 周 | AI / LLM 基础 | 能讲清 Transformer 与 LLM 推理流程，有可运行的 PyTorch 小实验 |
| 二 | 第 7–12 周 | 应用开发（Prompt / RAG） | 一个可用的个人知识库 RAG 问答小应用 |
| 三 | 第 13–18 周 | Agent 与工程化 | 一个带工具调用的 Agent demo + 评测记录 |
| 四 | 第 19–24 周 | 端侧 AI 与综合项目 | Android 端侧 AI demo + 综合项目收尾复盘 |

## 阶段一：AI / LLM 基础（第 1–6 周）

| 周次 | 主题 | 关键任务 | 产出 |
| --- | --- | --- | --- |
| W1 | 环境与 Python 复习 | 建 venv、装依赖、NumPy/Pandas 基本操作 | `notes/w01-环境与numpy.md` + 1 个 notebook |
| W2 | 数学直觉补底 | 线性代数（矩阵/向量）、导数与梯度、概率基础 | `notes/w02-数学直觉.md` + 手写梯度下降小脚本 |
| W3 | 经典机器学习 | 回归/分类/过拟合/评估指标，Sklearn 跑通一两个模型 | `labs/w03-sklearn-demo.ipynb` |
| W4 | 深度学习入门 | 神经网络、反向传播、PyTorch 训练循环 | `labs/w04-pytorch-mnist.ipynb` |
| W5 | Transformer 与注意力 | 读《Attention Is All You Need》要点，手写最小 attention | `notes/w05-transformer.md` + 代码验证 |
| W6 | LLM 是怎么工作的 | Token、Embedding、自回归生成、上下文窗口、采样参数 | `notes/w06-llm原理.md` + 阶段一复盘 |

## 阶段二：应用开发（第 7–12 周）

| 周次 | 主题 | 关键任务 | 产出 |
| --- | --- | --- | --- |
| W7 | Prompt 与上下文工程 | 系统提示、少样本、结构化输出、常见失败模式 | `prompts/ai-workflow-prompts.md` 扩充 |
| W8 | Embedding 与向量检索 | 文本切分、向量库选型、相似度检索 | `labs/w08-embedding-retrieval.ipynb` |
| W9 | 最小 RAG 问答 | 把个人笔记做成可检索问答 | `projects/rag-qa/` 初版 |
| W10 | RAG 评估与优化 | 检索命中率、重排、引用溯源、bad case 记录 | `projects/rag-qa/EVAL.md` |
| W11 | Function Calling | 工具定义、参数校验、调用循环 | `labs/w11-tool-calling/` demo |
| W12 | 阶段二复盘 | 整理应用架构图与踩坑记录 | `weekly/` 复盘 + 阶段二小结 |

## 阶段三：Agent 与工程化（第 13–18 周）

| 周次 | 主题 | 关键任务 | 产出 |
| --- | --- | --- | --- |
| W13 | Agent 范式 | ReAct、规划与执行、记忆机制 | `notes/w13-agent范式.md` |
| W14 | Agent 编排 | LangGraph / 其他编排框架选型与最小 demo | `labs/w14-agent-graph/` |
| W15 | MCP 与工具生态 | 理解 MCP 协议、接入一个本地工具 | `notes/w15-mcp.md` |
| W16 | 评测与可观测 | 构造评测集、记录 trace、失败分类 | `projects/agent-demo/EVAL.md` |
| W17 | 推理部署与成本 | 本地模型（Ollama 等）、量化、延迟与成本估算 | `notes/w17-部署与成本.md` |
| W18 | 微调入门 | LoRA/PEFT 概念与一次小规模微调实验 | `labs/w18-lora/` + 阶段三复盘 |

## 阶段四：端侧 AI 与综合项目（第 19–24 周）

| 周次 | 主题 | 关键任务 | 产出 |
| --- | --- | --- | --- |
| W19 | 端侧 AI 概念 | LiteRT / AI Edge Gallery / Gemini Nano 定位与设备限制 | `notes/w19-端侧ai概览.md` |
| W20 | 端侧模型体验 | 在 Android 设备上跑通一个端侧推理 demo | `labs/w20-on-device-demo/` |
| W21 | Android 集成实践 | 把轻量 AI 能力接入一个 Demo App（如文本分类/摘要） | `projects/android-edge-ai/` |
| W22 | 综合项目冲刺一 | 选题、搭骨架、跑通主流程 | `projects/final/` 代码 |
| W23 | 综合项目冲刺二 | 补测试、写 README、做性能与失败案例分析 | `projects/final/README.md` |
| W24 | 收尾与复盘 | 整理作品、更新路线、规划下一阶段 | 24 周总结复盘 |

## 使用说明

- 每周开始前从本表取出当周主题，写进 `docs/weekly-template.md` 对应周文件。
- 每周结束在 `weekly/` 下留下 `YYYY-Wxx.md` 复盘，不求长，求真实。
- 进度偏差超过 2 周时，优先砍掉扩展任务（如微调、多模态），保住主线：LLM 基础 → RAG → Agent → 端侧。
