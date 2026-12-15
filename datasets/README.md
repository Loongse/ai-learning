# 📦 示例数据集说明 (Datasets)

本目录用于存放学习、练习和测试用的小型示例数据集（Sample Datasets），或记录大型公开数据集的下载与预处理脚本。

---

## ⚠️ 重要规范

1. **禁止提交超大文件**：
   - 超过 50MB 的大型原始数据集（如完整的 ImageNet、大规模维基百科语料等）**严禁直接提交到 Git**。
   - 根目录 `.gitignore` 已默认忽略 `data/` 和 `datasets/` 下的大型文件。
2. **小样本保留**：
   - 可在 `datasets/samples/` 下存放少于 100 行的 JSONL / CSV 样例数据，便于单元测试或快速验证代码逻辑。
3. **编写下载脚本**：
   - 推荐编写 `download_data.py` 或 `download_data.sh` 脚本，从 HuggingFace Datasets、Kaggle 或 ModelScope 自动化拉取数据。
