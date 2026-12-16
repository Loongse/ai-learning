# 学习路线（3 个 Sprint，共 24 周）

> 定位：在职移动端 / Android 开发（**不是测试岗**；写自动化测试只是为了提效和给 AI 赋能），每周 5–8 小时。
> 方向：**A · 往端侧 AI 应用开发走**——把 AI 能力真正集成进业务 App 并落地，不做"调通官方 Demo"的聊天套壳。
> 结构：3 个可独立交付的 Sprint，任何一段断更都不影响前一段已交付的成果。
> **保底规则**：任何一周至少 1 个最小可运行 commit；最忙的周可跳过复盘（周报已取消，只在每个 Sprint 收口写复盘）。单实验 Timebox 2 小时。

## 只读不写清单（降级不深入）

以下内容只要求看懂架构图与核心概念，**不写代码**，需要时再回补：

- 经典机器学习（Sklearn / XGBoost）——整段跳过
- vLLM / 服务端并发部署——只读架构与选型
- LoRA / 全参微调编码——只了解概念，不跑训练
- 多模态（Diffusion / TTS / ASR）——不纳入主线
- 数学：只补反向传播、注意力所需的最小直觉，不系统复习线代概率

---

## Sprint 1：云端工程基线（W1–W5，5 周）

> 状态（2026-12-16）：W1/W3/W4/W5 已验收（评测集 12 主 + 8 留出 = 20，全部通过）；W2 代码完成（断网 / 401 / 超时 / MAX_TOKENS 故障注入未逐项验证）；复盘与遗留债见 [weekly/sprint-01.md](weekly/sprint-01.md)。

**交付物**：一个纯 Kotlin/JVM Gradle CLI 工具：
- OkHttp 直连 LLM REST，带 **responseSchema 结构化输出 + 客户端二次校验**
- 带 **超时 / 重试 / 错误分类（可重试 · 配置错 · 模型行为错）**
- 附带 **≥20 条评测集** 与 `./run-eval`（L1 协议 / L2 约束 / L3 语义三层判定，输出通过率 + Avg/P95 + 失败明细）

| 周次 | 主题 | 任务 | 产出 / 验收 |
| --- | --- | --- | --- |
| W1 | 起步跑通 baseline | 建 Kotlin/JVM Gradle 工程，跑通 `labs/01-android-llm-baseline`：10 条 cases + 耗时统计 | 终端跑完 10 条，打印每条耗时与通过率 |
| W2 | 客户端工程化 | 超时 5s/20s/35s、重试 2 次指数退避、错误三分类；`responseSchema` + 二次校验；Prompt 提到 `prompts/v1.txt` | 断网 / 非法 Key / 超时 / `MAX_TOKENS` 截断都能给出可解释的失败类型 |
| W3 | 评测闭环 | 用例扩到 20+（含边缘与对抗），`type` 分层判定，`./run-eval` 输出报表并落盘 `eval-runs/` | 一键回归输出通过率与失败明细，两次运行可横向对比 |
| W4 | Prompt / 模型迭代 | Prompt v2 对比 v1：Token 预算、截断策略、稳定性；记录 Token 消耗 | 回归通过率不降，`NOTE.md` 有 v1 vs v2 对比数据 |
| W5 | 最小 RAG 收口 | 切分 + Embedding + 检索 + 引用，对一份自己的文档答 5 个问题 | Mini RAG demo 可跑；Sprint 1 交付说明（架构 + 限制） |

> Function Calling / 工具调用挪到 Sprint 3 的本地 Agent 环节一起做。

## Sprint 2：端侧推理落地到 Android App（W6–W15，10 周）

> 真机：**vivo X200s**（天玑 9400+ / MT6991 + Immortalis-G925，12/16GB RAM，OriginOS 支持 GMS，**无 AICore / Gemini Nano**）。
> 选型结论：**LiteRT-LM（CPU/GPU）为主线**（Manifest 需显式声明 OpenCL 原生库，否则 GPU 初始化报错）；MediaPipe GenAI 已过时/维护期，不作主线；**Gemini Nano / ML Kit GenAI 高概率不可用**（vivo 未搭载 AICore）；llama.cpp (JNI) 作备选。
> 主线顺序：**先在真机把 App 推理链路跑稳 → 再补模型转换与硬件加速 → 最后补齐分发、分级和工程化验证**。

**交付物**：`projects/android-edge-assistant/` —— 可独立安装展示的端侧 AI Android App + `BENCHMARK.md`（架构图、量化对比、加速比、温控与 OOM 边界实测）。

| 周次 | 主题 | 任务 | 产出 / 验收 |
| --- | --- | --- | --- |
| W6 | 端侧首跑（不自转模型） | 新建 Android Demo App，引入 LiteRT-LM Kotlin 依赖；从 HuggingFace LiteRT community 下载预转换的 Qwen3-0.6B `.litertlm`（INT4），push 到设备私有目录，协程实现流式输出 | 真机离线（飞行模式）稳定吐流式中文回答；UI 主线程无卡顿/ANR |
| W7 | 生命周期与内存治理 | Engine 封装进程级单例；初始化移入后台 Dispatcher；首帧加载的取消/重试；正确 `close()` 释放 Conversation/Session；处理切后台、配置变更与取消生成 | 连续对话 20 轮 + 反复进出后台 10 次无泄漏、无 OOM 崩溃；记录冷/热启动加载耗时（验证 cacheDir 复用） |
| W8 | 硬件加速与降级 | `EngineConfig` 切换 Backend.CPU / GPU（配置 Manifest 原生库声明）/ NPU；写"优先 NPU→GPU→CPU，初始化失败自动降级 CPU"的策略封装 | 同机型 CPU vs GPU/NPU 的 TTFT 与 tokens/s 实测对比表；强制注入 GPU 失败可无感回退 CPU |
| W9 | 模型转换与量化实操 | 在 Linux 或 Google Colab 用 `litert-torch` 将 1B–3B HuggingFace 权重转为 `.tflite` 并打包为 `.litertlm`；至少产出 INT8 与 INT4（block32）两版 | 两份自转模型均能在 App 加载运行；记录体积压缩比与中文输出退化样本 |
| W10 | 端侧工程化回归套件 | 复用 Sprint 1 的 `cases.jsonl` 与 L1–L3 判定逻辑，写轻量 androidTest（或 adb 触发的内部调试入口），自动在真机跑完 10–20 条用例并抓 `Debug.MemoryInfo` PSS 峰值 | 一键跑出"模型规格 × 后端 (CPU/GPU/NPU)"的精度、TTFT、tokens/s、峰值内存基线表，防隐形劣化 |
| W11 | 按需下载与模型管理 | 模型按需下载：OkHttp/WorkManager 断点续传 + SHA-256 校验 + 磁盘空间预检 + 原子替换与旧版本清理；若有海外 Play 发布计划，验证 Play for On-device AI（AI Pack） | 杀进程/断网恢复后能续传；校验失败自动清理残件；APK 不含模型权重（增量 ≤30MB） |
| W12 | 设备分级与温控降级 | `DeviceTierEvaluator`：读可用 RAM、SoC 型号、API Level，分 S（3B/4B）/ A（1B）/ B（禁端侧→云端）三档；接入 PowerManager 监听温控（THERMAL_STATUS_SEVERE 及以上主动限流或切云） | 模拟低内存与高温时路由层自动切档位或提示回退云端，不触发系统杀进程 |
| W13 | 端云统一契约与结构化输出 | 把 Sprint 1 的 `TodoParser`/业务解析器抽象为 `LlmGateway` 接口，云端 Gemini REST 与端侧 LiteRT-LM 共享同一套 Prompt、JSON 二次校验与错误三分类 | 同一份业务用例一键切换 Cloud / On-device 后端均可跑通，端侧 JSON 失败有确定性重试或兜底 |
| W14 | 端侧多模态或本地轻量 RAG | 二选一：A）接入 Gemma-3n 跑通"本地拍照/选图 → 端侧图文理解"；B）端侧 Embedding + 本地向量检索（AppSearch / ObjectBox）做最小本地 RAG | 飞行模式下端到端跑通选定场景，验证峰值内存与安全水位 |
| W15 | Sprint 2 收口交付 | 整理为可独立安装展示的 `projects/android-edge-assistant/`，输出 `BENCHMARK.md`（架构图、量化对比、加速比、温控与 OOM 边界实测） | 完整端侧 AI Android 工程仓库与实测数据，可进入 Sprint 3 端云路由 |

**裁剪红线**
- **绝不能省**：W6（真机跑通）、W7（内存与生命周期）、W8（硬件加速与降级）、W10（端侧基线度量）、W12（设备分级与温控）。
- **可压缩/后移**：W14（可整体后移到 Sprint 3）；W9（时间紧可先跳过自转模型，用社区同模型 INT8 vs INT4 预转换包做对比）；W11 的 Play AI Pack（目标市场仅国内可跳过）。

## Sprint 3：端云协同综合项目（W16–W24，9 周）

**交付物**：带端云路由 + 本地轻量 RAG/Agent 的综合 App，含完整评测集与安全边界。

| 周次 | 主题 | 任务 | 产出 / 验收 |
| --- | --- | --- | --- |
| W16 | 端云路由 | 规则/分类器/置信度决定本地或云端 | 路由决策表 + 离线/弱网/正常三种网络下的行为验证 |
| W17 | 本地轻量 RAG | 端侧 Embedding + 本地向量检索 | 离线对本地文档问答可用，给出耗时 |
| W18 | 本地 Agent | 函数调用 + 工具权限白名单 | 越权调用被拒绝并有日志 |
| W19 | 安全与合规 | 敏感信息脱敏、Prompt 注入基础防护、BFF 鉴权代理 | 对抗用例 ≥5 条全部被拦截或安全降级 |
| W20 | 离线与降级 | 非 AI 兜底、同步冲突、模型不可用提示 | 断网/超时/模型缺失下仍有可用降级路径 |
| W21 | 综合项目冲刺一 | 搭骨架、跑通主流程 | 主链路可演示 |
| W22 | 综合项目冲刺二 | 补齐功能与异常路径 | 功能完整，可安装演示 |
| W23 | 评测回归与复测 | 评测集回归、性能复测、README、3 分钟演示脚本 | 评测报告 + 性能报告 v2 |
| W24 | 收尾复盘 | 作品归档，回填主题索引与路线 | 24 周总结；README 主题索引表完整 |

## 必读资料与禁读清单

| Sprint | 必读（1–2 个） | 这个阶段绝对不要看 |
| --- | --- | --- |
| Sprint 1（W1–W5） | Gemini API Structured Outputs 官方文档；Android AI 总览（理解端云定位） | 不要看 LangChain/LangGraph 复杂编排、不要刷 vLLM 分布式部署、不要看 Transformer 完整公式推导视频 |
| Sprint 2（W6–W15） | LiteRT-LM Android Kotlin 快速上手 + GitHub Kotlin 文档；LiteRT-LM NPU 加速指南 + litert-torch 转换仓库 + Play for On-device AI | 不要看 2023 年前的旧 TensorFlow Lite Interpreter 教程（官方已全面转向 Compiled/CompiledModel API 与 LiteRT-LM）；不要去学 CUDA 算子手写或 LoRA 预训练调参 |
| Sprint 3（W16–W24） | Gemini Nano 与 AICore 混合架构；ML Kit GenAI APIs（自定义 Prompt / Agent / Embedding） | 不要研究多智能体自洽框架、多租户向量数据库集群（Milvus/ES 调优）；聚焦端侧轻量检索 + 端云无感路由 + 隐私脱敏 |

> Sprint 3 必读中的 Gemini Nano / AICore 作为端云混合架构参考；本机 vivo X200s 无 AICore，真机主线仍以 LiteRT-LM 为主。

> 资料中的版本号/命令以阅读时官方 README 为准；模型转换链路已确认：**GGUF 不能直接转 `.tflite`/`.litertlm`**，LiteRT 生态须从 HuggingFace Safetensors / PyTorch 原始权重出发（HuggingFace → `.tflite` → `.litertlm`，用 `litert-torch`，在 Linux/Colab 跑）。

---

## 每个阶段的固定验收项

1. **最小离线评测集**：每个项目 20–50 条真实用例（含边缘 Case、对抗输入），每次改 Prompt 或换模型跑自动回归。
2. **结构化输出与容错**：JSON Schema 强约束、解析失败重试、超时熔断、非 AI 兜底路径。
3. **端侧遥测**：TTFT、生成速度、峰值内存、包体积增量、连续推理温升。
4. **安全边界**：客户端不硬编码 Key；明确哪些任务留端侧（低延迟/隐私/离线）、哪些上云端（复杂推理/长上下文）。

## 与本职工作的连接点

本职是移动端开发，自动化测试/评测是**提效和验证的手段**，不是转型方向。Sprint 2 的主产出仍是端侧推理集成进 App 的能力；附带做出来的性能/精度验证工具（批量跑、TTFT、内存、机型分级）是工程化加分项，能证明"AI 功能上了真机能测、能控、能兜底"，也最容易写成简历亮点。
