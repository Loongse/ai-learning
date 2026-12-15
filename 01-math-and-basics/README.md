# 📐 01. 数学基础与科学计算 (Math & Basics)

AI 学习的核心基石是数学直觉和科学计算工具。本模块旨在用代码实现数学概念，建立对向量、矩阵、概率及优化的深刻理解。

---

## 📚 学习大纲

### 1. 线性代数 (Linear Algebra)
- **核心概念**：标量、向量、矩阵、张量 (Tensor)
- **矩阵运算**：点积、矩阵乘法、转置、逆矩阵、范数 (L1/L2)
- **特征与分解**：特征值与特征向量、SVD (奇异值分解)、PCA 主成分分析原理

### 2. 微积分与最优化 (Calculus & Optimization)
- **导数与偏导数**：多元微积分、梯度的几何含义
- **链式法则 (Chain Rule)**：反向传播 (Backpropagation) 的数学本质
- **凸优化与梯度下降**：学习率、动量 (Momentum)、鞍点与局部极值

### 3. 概率论与数理统计 (Probability & Statistics)
- **基础分布**：高斯正态分布、伯努利分布、多项式分布
- **统计学核心**：期望、方差、协方差、最大似然估计 (MLE)、最大后验估计 (MAP)
- **信息论**：信息熵 (Entropy)、交叉熵 (Cross-Entropy)、KL 散度 (KL Divergence)

### 4. 科学计算核心库 (Scientific Python Stack)
- `numpy`: 多维数组切片、广播机制 (Broadcasting)、矢量化计算加速
- `pandas`: Series 与 DataFrame、缺失值处理、GroupBy 数据分组、透视表
- `matplotlib` & `seaborn`: 数据分布可视化、损失函数变化曲线绘制

---

## 🗂️ 建议文件结构

```text
01-math-and-basics/
├── README.md
├── 01_linear_algebra_numpy.ipynb     # 线性代数与 NumPy 矩阵实战
├── 02_calculus_gradient_descent.ipynb # 梯度下降法与自动求导原理
├── 03_probability_information_theory.ipynb # 概率论与交叉熵推导
└── 04_pandas_data_exploration.ipynb  # Pandas 数据清洗与探索性分析 (EDA)
```
