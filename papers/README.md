# 📄 经典与前沿论文阅读笔记 (AI Papers Reading Notes)

“站在巨人的肩膀上”——记录每一篇精读论文的背景、核心创新点、方法论、实验结论以及个人启发。

---

## 📌 论文精读模板

建议每次阅读论文时，在当前目录下新建文件（如 `2017_Attention_Is_All_You_Need.md`），并参考以下结构：

```markdown
# 论文标题 (英文 + 中文翻译)

- **作者 / 团队**：
- **发表年份与会议/期刊**：(如 NeurIPS 2017 / ArXiv)
- **论文链接**：[ArXiv URL](https://arxiv.org/abs/...)
- **官方 / 开源开源代码**：[GitHub URL](https://github.com/...)

---

### 1. 论文试图解决什么问题？(Motivation)
> 简述现有方法的痛点或局限。

### 2. 核心创新点 / 方案 (Core Contribution)
> 图解或结构化总结模型架构、关键公式推导。

### 3. 关键实验结果 (Experiments)
> 验证创新的基准测试与主要提升。

### 4. 个人收获与复现建议 (Takeaways)
> 对实际工程或后续研究的启发，复现避坑点。
```

---

## 📚 推荐必读清单 (Must-Read Classics)

### Transformer 与预训练基石
- [ ] **Attention Is All You Need** (Vaswani et al., 2017) - *Transformer 奠基之作*
- [ ] **BERT: Pre-training of Deep Bidirectional Transformers** (Devlin et al., 2018)
- [ ] **Language Models are Few-Shot Learners** (Brown et al., 2020) - *GPT-3 与 In-Context Learning*

### 大模型微调与对齐
- [ ] **LoRA: Low-Rank Adaptation of Large Language Models** (Hu et al., 2021)
- [ ] **QLoRA: Efficient Finetuning of Quantized LLMs** (Dettmers et al., 2023)
- [ ] **Training language models to follow instructions with human feedback** (Ouyang et al., 2022) - *InstructGPT*
- [ ] **Direct Preference Optimization (DPO)** (Rafailov et al., 2023)

### 智能体与推理范式
- [ ] **ReAct: Synergizing Reasoning and Acting in Language Models** (Yao et al., 2022)
- [ ] **Chain-of-Thought Prompting Elicits Reasoning** (Wei et al., 2022)
