# devlib_v6/javadoc 风格迁移记录（Paper API 样式）

## 背景与目标

将 `javadoc/` 的 HTML 呈现调整为参考目录 `D:/NewIDEAProjects/NewProjects-3rd/Paper/paper-api/build/docs/javadoc/` 的风格（暗色主题、Consolas/微软雅黑字体、橙色选中高亮），并在开头补充象征性介绍文本。

## 差异分析

- 参考目录由 javadoc 21 生成（根级 `stylesheet.css`、`script-dir/`、`index-all.html` 布局）；本仓库 `javadoc/` 由 javadoc 25 生成（`resource-files/`、`script-files/`、`index-files/` 布局）。两者 HTML 骨架不同，不能整目录照搬。
- Paper 的视觉风格集中在 `paper-api-theme.css`：通过覆盖 `:root` CSS 变量实现暗色配色与字体，另加少量布局规则。javadoc 25 基座样式表使用同一套变量名，主题可以干净移植。
- `javadoc/resource-files/paper-api-theme.css` 此前已被复制进仓库但未被任何 HTML 引用，且缺少 javadoc 25 特有变量的适配。

## 改动内容

- `javadoc/resource-files/paper-api-theme.css`：适配 javadoc 25 —— `main` 规则兼容 `.main-grid main`（特异性）、增加 `#reset-search` 按钮选择器、移除 `padding-top` 以避开固定导航高度、补充 `--table-header-color`、`--subnav-link-color`、`--member-heading-background-color`、`--toc-highlight-color`、`--pre-background-color`、`--pre-text-color`、`--max-content-width`、`--block-font-size` 等变量覆盖。
- 全部 413 个 HTML：在 `resource-files/stylesheet.css` 链接之后插入 `resource-files/paper-api-theme.css` 链接（相对路径随目录深度自适应）。
- `javadoc/index.html`：标题改为「概览 (PluginDevLib 开发文档)」；开头新增 `.header`/`.title`/`.block` 介绍块（框架简介、程序包导读、`README.md` 引导），结构对齐 Paper 概览页。
- `javadoc/overview-summary.html`（重定向页）：标题改为「PluginDevLib 开发文档」。

## 后续补充

- `javadoc/index.html` 程序包表的「说明」列已补全：30 个空单元格填入各程序包的中文说明（依据各 `package-summary.html` 的类简介撰写），`top.brmc.fo.remain.internal` 原有说明保留。

## 注意事项

- 以上改动作用于 javadoc 生成产物。若重新运行 javadoc，HTML 将被覆盖，主题链接注入与介绍文本会丢失（`paper-api-theme.css` 若由构建后脚本拷贝可保留）。如需持久化，建议生成时使用 `--add-stylesheet` 引入主题并以 `-overview` 指定介绍文件。
