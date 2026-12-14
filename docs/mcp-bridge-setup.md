# ShunCode Bridge MCP 使用规则与工具清单

本文档记录远程 Agent 接入 ShunCode Bridge（shuncode-bridge 0.7.6，MCP 协议 2025-03-26）后的操作规范，供后续系列工作遵循。

## 任务协调规则

- 每个多步任务开始前先调用 `set_todos(new_task=true)` 并给出完整计划；后续更新复用返回的 `task_id` 与 `expected_revision`。
- 任何时刻最多一个 `in_progress`；todo 保持目标级别，不按工具调用拆分。
- 步骤状态变化时发送完整有序列表（`mode=replace`）或带 `expected_revision` 的增量补丁（`mode=patch`）。
- 最终回复前必须发送终态快照并等待确认：全部完成发 `lifecycle=completed`，否则如实发 `blocked`/`cancelled`。不得依赖断连或空闲来结束任务。
- 瞬时进展用 `report_progress`，不写入 todo。任务历史仅保留最近 16 个任务、每任务 8 次更新。

## 工作方法

- 文件发现用 `find_files`（按名/路径 glob）或 `list_directory`；内容检索用 `search_files`；符号导航优先 `lsp`，不要用大范围文本搜索代替语义导航，且空的 LSP 结果不代表符号不存在。
- 编辑前先 `read_files`（携带 `version` 哈希），用 `apply_patch` 一次提交相关修改并传 `expected_versions` 防并发陈旧；失败后重读文件再重试。
- 编辑后用 `get_diagnostics` 检查，再用 `run_command` 跑构建/测试。
- 独立的读取、搜索、探测调用应并行发出；对同一文件的写入不并行。`cancel_command`、`get_command_output`、`send_command_input` 不排队，长任务随时可查可停。
- `run_command` 在 Windows 主机的 PortableGit Bash（ConPTY 真 PTY）中执行；省略 `cwd` 复用最近空闲终端；超时返回 `status=running`，命令不会被杀，用 `get_command_output` 继续读或 `cancel_command` 停止。
- `apply_patch` 要求目标父目录已存在；新建目录前先用 `run_command` 创建。

## 作用域与安全

- 默认作用域为整台本地 Windows 主机（工作区根：`/d/NewIDEAProjects/PluginDevLib/devlib_v6`）；优先处理 ShunCode 当前打开的工作区。工作区文件工具仅限工作区，外部路径用 `run_command` 先只读探明。
- 高危操作（打包、签名、安装、迁移、归档变更/恢复、批量移动）需要主机本地人工确认，AI 无法代批。

## 交付物规则

- 会话中产生的分析、审计、计划、评审类交付物，须在会话结束前写入仓库 `docs/`，命名为 `docs/mcp-<topic>.md`，LF 换行、无行尾空格，文档内引用改为仓库路径。
- 探针脚本、机器可读基线、日志默认不放 `docs/`，除非用户另行要求。

## 工具清单（15 项）

| 工具 | 用途 |
| --- | --- |
| `list_directory` | 列出工作区目录（深度 1-2） |
| `find_files` | 按 glob 查文件名/路径 |
| `search_files` | 文件内容搜索（默认字面量，可 regex/smart-case） |
| `read_files` | 批量读文本文件，返回 `sha256:` 版本哈希 |
| `read_image` | 读取图片元数据与 base64 |
| `apply_patch` | Codex 风格多文件补丁（Add/Update/Delete/Move），预检+原子落盘 |
| `lsp` | 语义导航：symbols/definition/references/implementation/hover |
| `get_diagnostics` | 读取 VS Code 诊断（含未保存状态） |
| `run_command` | Bash 命令/脚本（PTY，支持后台、交互） |
| `get_command_output` | 按 `command_id` 增量读输出 |
| `send_command_input` | 向运行中命令送输入 |
| `cancel_command` | 软中断/强停命令 |
| `set_todos` | 持久任务清单与生命周期 |
| `update_plan` | Codex 风格 plan 兼容层，映射到同一任务卡 |
| `report_progress` | 瞬时进度上报 |

## 当前工作区概况

- 项目：`top.brmc.devlib:PluginDevLib` 6.10.1 —— Minecraft Paper 插件开发框架。
- 构建：Gradle（Kotlin DSL），Kotlin 2.2.0，JVM target 1.8（JDK 8 toolchain），Paper API 1.21.11-R0.1-SNAPSHOT；项目依赖来自 `libs/`。
- 布局：`src/main/kotlin/top/brmc/devlib/**`（277 个 `.kt` 文件），根目录含 `build.gradle.kts`、`settings.gradle.kts`、`gradlew`、`README.md`、`jitpack.yml`。
