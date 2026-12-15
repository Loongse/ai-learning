# 🛠️ 05. 智能体与工具系统 (AI Agent & Tools)

从单次文本生成跃迁到具备推理、规划、工具调用、长期记忆与环境交互能力的自主智能体（Autonomous Agents）。

---

## 📚 学习大纲

### 1. Agent 核心架构与范式
- **ReAct 范式**：Reasoning (思考) + Acting (行动) + Observation (观察)
- **规划与决策**：Plan-and-Solve、反思 (Reflection / Reflexion)、自我修正
- **记忆机制**：短期记忆 (Working Buffer)、长期记忆 (Vector DB 检索历史记忆)

### 2. 工具调用与标准协议
- 函数调用 (Function / Tool Calling) 原理与规范
- **MCP (Model Context Protocol)**：开放上下文协议架构与客户端开发
- API 编排与沙盒代码执行

### 3. Agent 框架生态
- **LangChain / LangGraph**：状态图 (State Graph)、条件路由、持久化检查点
- **LlamaIndex**：基于数据索引的高级查询 Agent
- **多智能体协同 (Multi-Agent Systems)**：AutoGen、CrewAI 协作模式（组长-执行者、对抗辩论）

---

## 🗂️ 建议文件结构

```text
05-agent-and-tools/
├── README.md
├── 01_tool_calling_from_scratch.ipynb     # 手写最小化 Function Calling 循环
├── 02_react_agent_implementation.ipynb    # 纯原生手写 ReAct Agent
├── 03_langgraph_workflow_demo.ipynb       # 基于 LangGraph 的工作流与条件跳转
├── 04_multi_agent_collaboration.ipynb     # 多智能体角色扮演协同实验
└── 05_mcp_custom_tool_guide.md            # MCP 协议接入与自定义 Tool 开发
```
