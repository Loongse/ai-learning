# 🚀 实战项目演练 (AI Projects)

通过完整的端到端实战项目串联理论、算法与工程部署。每个子项目建议包含独立的代码、文档与运行方式。

---

## 💡 推荐实战项目选题

### 1. 个人本地私有化知识库问答 (Local RAG Assistant)
- **技术栈**：LangChain / LlamaIndex + ChromaDB + Ollama (开源轻量模型) + Streamlit
- **目标**：上传 PDF / Markdown / 笔记文档，实现切块、向量化、语义混合召回与高准确率问答。

### 2. 垂直领域专属助手微调 (Domain-Specific LLM Fine-Tuning)
- **技术栈**：HuggingFace Transformers + PEFT (QLoRA) + TRL + Unsloth
- **目标**：构造 1000~2000 条高质量问答对（如医疗常识、法律咨询、特定编程语言问答），微调 Qwen 或 LLaMA 模型并评估。

### 3. 自主研究员智能体 (Autonomous Research Agent)
- **技术栈**：LangGraph + 搜索引擎 API + MCP (Model Context Protocol)
- **目标**：给定复杂问题，Agent 自动拆解子任务、执行多轮搜索、整合信息并输出 Markdown 调研报告。

### 4. 图像风格化或局部重绘应用 (Diffusion Playground)
- **技术栈**：Diffusers + Stable Diffusion + ControlNet + Gradio
- **目标**：通过提示词与线稿控制生成指定风格图像，探索文生图工作流。

---

## 🗂️ 项目标准目录模板

```text
projects/
└── 01-local-rag-assistant/
    ├── README.md            # 项目说明与快速启动指南
    ├── requirements.txt     # 项目特定依赖
    ├── .env.example         # 环境变量示例
    ├── src/                 # 核心代码
    │   ├── loader.py        # 文档解析
    │   ├── retriever.py     # 向量检索
    │   └── app.py           # Streamlit / WebUI 界面
    └── data/                # 测试数据 (注意大文件不要提交)
```
