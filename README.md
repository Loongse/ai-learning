# 🧠 AI 学习知识库 (AI Learning Hub)

这是一个系统化的个人 AI 学习成长仓库，涵盖从数学基础、传统机器学习、现代深度学习到大语言模型（LLM）与智能体（Agent）的完整知识体系、实战代码、论文精读与实验记录。

---

## 🗺️ 学习路线与知识架构

```text
ai-learning/
├── ROADMAP.md                 # 24 周学习路线（4 个阶段、每周任务与产出）
├── docs/                      # 周复盘模板、笔记模板等规范文档
├── notes/                     # 每周学习笔记（按 wXX-主题.md 命名）
├── labs/                      # 编码实验（最小可运行代码）
├── prompts/                   # AI 使用原则与常用提示词
├── weekly/                    # 每周复盘（按 YYYY-Wxx.md 命名）
├── 01-math-and-basics/       # 数学基础、科学计算与工具链 (线性代数、概率论、NumPy/Pandas)
├── 02-machine-learning/      # 经典机器学习 (回归、分类、聚类、树模型、集成算法)
├── 03-deep-learning/         # 深度学习基石 (PyTorch、神经网络、CNN/RNN、Transformer 架构)
├── 04-large-language-models/ # 大语言模型技术 (预训练、微调 PEFT/LoRA、量化、RAG 检索增强)
├── 05-agent-and-tools/       # 智能体与工具系统 (LangChain、Function Calling、MCP 协议、多智能体)
├── 06-multimodal-and-cv-nlp/ # 多模态与视觉/自然语言专项 (CLIP、Diffusion、TTS/ASR)
├── papers/                   # 经典与前沿论文阅读笔记
├── projects/                 # 端到端实战项目练习
├── datasets/                 # 学习示例小型数据集与数据说明
└── resources/                # 学习资源整理、速查表、优质论文/课程链接
```

---

## 📁 各阶段目录指引

| 阶段 / 模块 | 核心内容 | 重点技术与实战 |
| :--- | :--- | :--- |
| **[01-数学与基础](01-math-and-basics/)** | 线性代数、微积分、概率论与数理统计 | NumPy 矩阵运算、Pandas 数据清洗、微积分自动微分直觉 |
| **[02-经典机器学习](02-machine-learning/)** | 特征工程、经典模型、评估指标 | Scikit-Learn、XGBoost、LightGBM、手写梯度下降 |
| **[03-深度学习基石](03-deep-learning/)** | MLP、反向传播、CNN、RNN、Transformer | PyTorch 核心范式、从零手写 Transformer、注意力机制 |
| **[04-大语言模型技术](04-large-language-models/)** | Prompt 工程、LoRA/QLoRA 微调、RAG、量化部署 | HuggingFace 体系、PEFT 微调、vLLM/Ollama 推理加速 |
| **[05-智能体与系统开发](05-agent-and-tools/)** | ReAct 范式、工具调用、LangChain、MCP 协议 | 记忆管理、自主 Agent 设计、多智能体协同 |
| **[06-多模态前沿](06-multimodal-and-cv-nlp/)** | 多模态大模型、文生图/Diffusion、语音模型 | CLIP、Stable Diffusion 原理与实战、Whisper |
| **[论文精读笔记](papers/)** | 奠基论文与最新 ArXiv 跟踪 | Attention Is All You Need、LoRA、InstructGPT 等 |
| **[实战项目演练](projects/)** | 综合能力沉淀与工程化部署 | 本地知识库助手、垂直领域微调模型、自动化 Agent |

---

## 🚀 快速上手与环境配置

### 1. 推荐开发环境
- **Python**: 3.10+ 或 3.11
- **包管理**: Conda / uv / venv
- **代码编辑器**: VS Code (推荐插件: Python, Jupyter) 或 Cursor

### 2. 环境初始化

```bash
# 1. 创建虚拟环境 (推荐使用 venv 或 conda)
python -m venv .venv

# 激活虚拟环境 (Windows PowerShell)
.venv\Scripts\Activate.ps1
# 激活虚拟环境 (Linux/macOS)
# source .venv/bin/activate

# 2. 安装学习基础依赖
pip install -r requirements.txt

# 3. 启动 JupyterLab 开始探索
jupyter lab
```

> **提示（GPU 支持）**：
> 如需使用 NVIDIA GPU 进行模型训练和推理，建议前往 [PyTorch 官网](https://pytorch.org/get-started/locally/) 单独安装适配本地 CUDA 版本的 PyTorch。

---

## 📝 学习规范与个人沉淀习惯

1. **理论与代码并重**：每篇理论学习笔记建议配有一个对应的 Jupyter Notebook 或 `.py` 验证脚本。
2. **规范命名**：
   - 理论笔记：`01_xxx理论.md`
   - 实战实验：`exp01_xxx.ipynb`
3. **保护敏感信息**：切勿将包含 API Key 的 `.env` 文件或大文件模型权重（`.pt`、`.bin`）提交到 Git。

---

## 🗓️ 学习节奏

- **周初**：看 [ROADMAP.md](ROADMAP.md) 确认本周主题，用 `docs/weekly-template.md` 建一份 `weekly/YYYY-Wxx.md`。
- **学习中**：笔记写到 `notes/wXX-主题.md`（模板 `docs/note-template.md`），实验放 `labs/wXX-实验名/`。
- **用 AI 学习**：提示词和原则见 [prompts/ai-workflow-prompts.md](prompts/ai-workflow-prompts.md)。
- **周末**：补完周复盘，把本周结论沉淀进笔记和项目目录，再规划下周。
