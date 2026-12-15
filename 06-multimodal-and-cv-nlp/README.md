# 🎨 06. 多模态与前沿方向 (Multimodal & Frontiers)

探索跨模态理解与生成的前沿技术，包括视觉语言大模型 (VLM)、文生图 Diffusion 架构以及语音处理。

---

## 📚 学习大纲

### 1. 跨模态表征与对比学习
- **CLIP (Contrastive Language-Image Pretraining)**：图文联合嵌入与零样本分类
- 视觉分词器 (Vision Tokenizer)：Patch Projection (ViT 架构)

### 2. 视觉语言大模型 (Vision-Language Models - VLM)
- LLaVA 架构：LLM + 投影层 (Projection) + 视觉编码器 (CLIP ViT)
- 多模态文档解析、图表问答、视频理解

### 3. 生成扩散模型 (Diffusion Models)
- DDPM (Denoising Diffusion Probabilistic Models) 正向加噪与反向去噪
- 隐空间扩散模型 (Latent Diffusion / Stable Diffusion)
- Conditioning 控制生成：ControlNet, LoRA 风格微调

### 4. 语音与音频处理
- Whisper 语音识别 (ASR) 原理与微调
- 语音合成 (TTS) 与音频生成模型

---

## 🗂️ 建议文件结构

```text
06-multimodal-and-cv-nlp/
├── README.md
├── 01_clip_zero_shot_classification.ipynb # CLIP 图文相似度与零样本分类
├── 02_llava_multimodal_inference.ipynb    # 开源 VLM 多模态对话推理
└── 03_diffusion_mini_ddpm.ipynb           # 简易玩具版 Diffusion 生成实验
```
