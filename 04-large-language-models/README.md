# 💬 04. 大语言模型技术 (Large Language Models)

深入学习生成式 AI 与大语言模型（LLM）的体系化技术，从 Prompt Engineering、模型调用、微调（PEFT/LoRA）到检索增强生成（RAG）和轻量化部署。

---

## 📚 学习大纲

### 1. LLM 核心原理与 Tokenization
- BPE (Byte Pair Encoding)、WordPiece 分词原理
- 因果语言建模 (Causal LM / Decoder-only) vs 掩码语言建模 (Masked LM / Encoder-only)
- 上下文窗口 (Context Window)、KV Cache 机制与推理显存开销

### 2. 提示工程 (Prompt Engineering)
- Few-shot Prompting、Chain-of-Thought (CoT 思维链)
- 方向性刺激、结构化输出约束 (JSON Mode, Function Calling Schema)

### 3. 模型微调技术 (Fine-Tuning)
- 全参数微调 (Full Fine-Tuning) vs 参数高效微调 (PEFT)
- **LoRA (Low-Rank Adaptation) & QLoRA**：低秩分解原理、秩 (rank) 与 alpha 设定
- 监督微调 (SFT) 数据集格式构建 (ShareGPT, Alpaca)
- 对齐技术：RLHF, DPO (Direct Preference Optimization), PPO

### 4. 检索增强生成 (RAG - Retrieval-Augmented Generation)
- 文档加载与分块策略 (Chunking Strategies)
- Embedding 向量化模型对比 (BGE, OpenAI text-embedding-3)
- 向量数据库使用：FAISS, Chroma, Milvus
- 混合检索 (Dense + Sparse/BM25) 与重排序 (Reranking)

### 5. 高性能推理与量化部署
- 模型量化技术：GPTQ, AWQ, GGUF (llama.cpp)
- 推理引擎实战：vLLM, Ollama, TGI (PagedAttention 机制)

---

## 🗂️ 建议文件结构

```text
04-large-language-models/
├── README.md
├── 01_tokenizer_and_api_basics.ipynb      # Tokenizer 原理与主流 LLM API 调用
├── 02_prompt_engineering_patterns.ipynb   # 提示词工程模式实战 (CoT/Few-Shot/JSON)
├── 03_rag_from_scratch.ipynb              # 从零手写迷你 RAG 系统 (切分+向量+检索)
├── 04_lora_finetune_practice.ipynb        # 基于 PEFT/LoRA 的开源大模型微调
└── 05_quantization_and_ollama_setup.md    # 量化原理与本地 Ollama/vLLM 部署手册
```
