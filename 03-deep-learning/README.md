# 🧠 03. 深度学习基石 (Deep Learning)

本模块聚焦于现代深度学习的核心机制与通用框架（PyTorch），深入理解神经网络的构建、训练技巧与典型架构（MLP、CNN、RNN、Transformer）。

---

## 📚 学习大纲

### 1. PyTorch 核心范式
- Tensor 基础运算与 GPU 加速 (`tensor.to('cuda')`)
- 自动求导机制 (`torch.autograd`)
- 模块构建规范 (`torch.nn.Module`, `forward`)
- 数据加载管线 (`Dataset`, `DataLoader`, 数据增强)
- 训练循环 (Training Loop, Loss, Optimizer, LR Scheduler)

### 2. 神经网络结构演进
- **多层感知机 (MLP)**：全连接层、激活函数 (ReLU, GELU, Swish)
- **卷积神经网络 (CNN)**：卷积核、池化、残差连接 (ResNet)
- **循环神经网络 (RNN / LSTM / GRU)**：序列建模、时序隐藏状态、梯度消失/爆炸
- **Transformer 架构 (现代 AI 基石)**：
  - 自注意力机制 (Self-Attention)
  - 缩放点积 (Scaled Dot-Product) 与多头注意力 (Multi-Head Attention)
  - 位置编码 (Positional Encoding: Sinusoidal / RoPE / ALiBi)
  - 层归一化 (LayerNorm / RMSNorm) 与 前馈网络 (FFN / SwiGLU)

### 3. 训练与调优技巧
- 权重初始化 (Xavier, Kaiming)
- 优化器深入：SGD vs Adam vs AdamW
- 学习率预热与余弦退火 (Warmup & Cosine Annealing)
- 混合精度训练 (AMP: `torch.cuda.amp`)

---

## 🗂️ 建议文件结构

```text
03-deep-learning/
├── README.md
├── 01_pytorch_basics_and_autograd.ipynb     # PyTorch 基础与自动求导
├── 02_mlp_from_scratch.ipynb               # 从零搭建多层感知机
├── 03_cnn_image_classification.ipynb       # CNN 与 CIFAR-10 图像分类
├── 04_transformer_from_scratch.ipynb       # 【核心】从零手写 Transformer
└── 05_deep_learning_tricks_and_tuning.ipynb # 优化器、混合精度与调优技巧
```
