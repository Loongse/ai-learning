# 🤖 02. 经典机器学习 (Machine Learning)

在进入深度学习之前，掌握经典机器学习算法与特征工程是理解模型泛化、过拟合/欠拟合以及评估指标的关键。

---

## 📚 学习大纲

### 1. 机器学习工作流
- 监督学习 vs 无监督学习 vs 半监督/强化学习
- 数据划分：训练集 (Train)、验证集 (Val)、测试集 (Test)、K折交叉验证 (K-Fold CV)
- 偏差与方差权衡 (Bias-Variance Tradeoff)、过拟合防治 (正则化 L1/L2)

### 2. 经典算法实现与原理
- **线性模型**：线性回归 (Linear Regression)、逻辑回归 (Logistic Regression)
- **支持向量机**：SVM 间隔最大化与核技巧 (Kernel Trick)
- **树模型与集成学习**：
  - 决策树 (ID3, C4.5, CART)
  - Bagging：随机森林 (Random Forest)
  - Boosting：AdaBoost, GBDT, XGBoost, LightGBM, CatBoost
- **聚类与降维**：K-Means, DBSCAN, PCA, t-SNE

### 3. 模型评估指标
- **分类指标**：Accuracy, Precision, Recall, F1-Score, ROC-AUC, 混淆矩阵
- **回归指标**：MSE, RMSE, MAE, R²-score

---

## 🗂️ 建议文件结构

```text
02-machine-learning/
├── README.md
├── 01_linear_and_logistic_regression.ipynb # 线性回归与逻辑回归
├── 02_decision_tree_and_forest.ipynb       # 决策树与随机森林
├── 03_xgboost_lightgbm_churn_pred.ipynb    # XGBoost/LightGBM 实战预测
├── 04_unsupervised_kmeans_pca.ipynb        # 聚类与主成分分析
└── 05_evaluation_metrics_guide.ipynb       # 评估指标体系全解析
```
