# Java → Kotlin 迁移记录

本文件记录 `devlib_v6_KotlinCode` 从 Java 迁移到 Kotlin 的过程、构建配置、KDoc 规范和兼容性验证结果。迁移日期：2026-12-15。

## 1. 结果概览

- 源码：`src/main/kotlin/top/brmc/devlib/**`，277 个 `.kt` 文件，88,872 行；`src/main/java` 已删除，文件中无 `.java` 源文件。
- 原 Java 备份：工作区根下 `devlib_v6_KotlinCode_java_backup_20261215/`（877 个文件、约 131 MB，包含原 `src/main/java`）。
- 原 `package-info.java` 已转换为 `remain/internal/package-info.kt`（KDoc 说明 + package 声明）。
- 构建：Kotlin 2.2.0、JVM 字节码目标 1.8（class 文件 major version 52）、JDK 8 toolchain、Gradle 8.14.3。Gradle 本身也验证过可在 JDK 8（Temurin 1.8.0_492）下完成 `clean build`。
- 产物：`build/libs/PluginDevLib-6.10.1.jar`（2,123,284 字节，775 个 class，包含 `data.db` 资源，不打包外部依赖）。
- 构建结果：`gradlew.bat clean build --offline` **BUILD SUCCESSFUL**；`publishToMavenLocal` 成功。
- KDoc：所有 Javadoc 注释已转为 KDoc；KDoc 内 JavaDoc 内联标记和 HTML 残留扫描为 0。
- Java 兼容性：静态方法/字段通过 `@JvmStatic`/`@JvmField` 保留，checked `throws` 无缺失，无缺失类；仍存在 finality 差异（Kotlin 默认 final）以及少量 utility 类构造器/装箱类型/合成桥方法差异，详见第 5 节和 API 比较报告。
- 二次清理：已清除项目全限定名与 `.Companion` 引用；最终仅保留 4 处项目 FQN、41 处自限定符、77 处外部/`java.lang` FQN（均为重名冲突、变量/继承成员遮蔽或 Kotlin/Java 映射所需）；import 审计无未使用或重复项，KDoc 与清理前逐块一致。

> 本次只完成源码和本地构建；未执行 git 推送（目标项目没有 `.git`，也未初始化 git）。

## 2. 转换流程

### 2.1 先备份

用 robocopy 复制整个项目（排除 `build/` 和 `.gradle/`）到 `devlib_v6_KotlinCode_java_backup_20261215/`，保留 277 个 Java 源文件、Gradle 构建文件、README 和 libs 等。

### 2.2 delombok 展开 Lombok

原项目 153 个文件使用 Lombok（`@Getter`、`@RequiredArgsConstructor`、`@Data` 等），Kotlin 编译器不会处理这些 Java 注解处理器。先使用 `libs/lombok-1.18.32.jar` 的 `delombok` 对全部 Java 源码展开：

- 输出：`.tmp/delombok-src/`（277 个文件，与 `src/main/java` 一一对应）。
- delombok 展开出的构造器、getter 等成为 J2K 可以直接转换的普通 Java 代码。
- 转换后源码已不再依赖 Lombok；构建脚本中的 Lombok `compileOnly`/`annotationProcessor` 已移除，源码中无 `lombok.*` 引用（`@SneakyThrows` 残留改为 Kotlin 直接 `throw`）。

### 2.3 IntelliJ IDEA K2 J2K 批量转换

使用本机 IntelliJ IDEA 2025.3.1 内置 Kotlin 插件的 K2 J2K 引擎批量转换 `.tmp/delombok-src`：

- 工具：`.tmp/j2k-plugin/`（自定义插件，隔离的 headless IDEA 实例），复现说明在 `.tmp/j2k-report.md`。
- 结果：`.tmp/j2k-out/`，**277/277 成功**，无失败/缺失，manifest 在 `.tmp/j2k-manifest.json`。
- 关键约束：跳过注册的 K2 预处理器 `K2TypeArgumentsExpander`，因为它在 headless 批量模式下会 `commitAndUnblockDocument` 导致 Java PSI 失效（`Invalid PSI Element ... different providers ...`）。其余转换由 `NewJavaToKotlinConverter`/`K2J2KConverterExtension` 正常执行。
- J2K 转换输出仍是待后处理的 Kotlin 文本（J2K 自带 post-processing 在此环境中没有全部 IDE 意图处理）：保留了 Java 风格 `@Override`、`@NonNull`/`@Nullable`、未展开的静态成员访问、较宽的可空推断和不可变集合类型等，随后由脚本和人工/Agent 编译修复完成。

### 2.4 机械后处理

按可复查的脚本依次处理（脚本在 `.tmp/tools/`）：

| 处理 | 说明 / 统计 |
| --- | --- |
| 基础清理 | 去掉 delombok 头注释 150 个；`@Override` 注解 967 处（827 处补 `override`，其余已有 `override`）；删除 `@NonNull`/`@Nullable` 注解 384 处 |
| Deprecated/大小写/getClass | 去重或补 message 138 处；`getClass()` → `.javaClass` 237 处；`toLowerCase/toUpperCase` → `lowercase/uppercase` 101 处 |
| 去可空化（临时） | 删除 J2K 宽松推断的 9,508 个类型 `?` 标记（`?.`/`?:`/`as?` 保留）。编译修复阶段按原 Java/J2K 语义逐处恢复必要可空 |
| 集合可变化 | `List/Map/Set/Collection` → `MutableList/MutableMap/MutableSet/MutableCollection` 928 处，修复大量原地 `.add/.put/.remove` 调用 |
| `Object` → `Any` | 998 处。Kotlin 的 `java.lang.Object` 类型与 `String` 等 Kotlin 类型不能直接互赋，统一为 `Any` |
| 静态兼容注解 | 1890 个 `@JvmStatic`（1429）/`@JvmField`（461）注入到 `object`/`companion object` 成员（含 `@JvmOverloads` 生成的构造器兼容），并跳过 `override`/`private`/`internal`/`const` 等不适用成员 |
| Java 方法语义 | 按编译错误修复 `charAt`/`getMessage`/`entrySet`/`getKey` 等属性访问、`equalsIgnoreCase`、`String.valueOf`/`String.join`、`toArray`、装箱与隐式数值转换、`Class` 原始类型和 `javaPrimitiveType` 空断言等 |
| Kotlin 风格 | 去掉 4,333 个 `kotlin.*` 默认导入限定名（`kotlin.Int` → `Int` 等）；保留 3 个文件的 `kotlin.Array` 限定，因为这些文件导入了 `java.lang.reflect.Array` 或 `java.sql.Array`，避免名称遮蔽 |

> 去可空化和集合可变化只是把 J2K 转换文本推进到可编译基线；随后按原始 Java 语义恢复了接口/类的可空签名（例如 NBT 接口、`SerializedMap` getter、`SerializeUtil`、`Common`、`ReflectionUtil`、`Valid` 等），不保留全局去可空化的副作用。

### 2.5 编译修复与协作

机械处理后第一次 `compileKotlin` 有 8,783 条错误。之后：

1. 按类/成员语义做机械修复（静态成员、集合、数值、nullability、`open`/`override`、接口默认方法、可见性等）。
2. 用 8 个修复组按包并行处理 277 个文件，并通过共享任务板协调跨组签名变化：
   - remain/nbt、remain 其余、model + Remain、devlib 根包、collection + database、menu + settings、jsonsimple + command + plugin、HookManager + 小包。
3. 修复期间多次用 Kotlin 2.2.0 编译器 / JVM 1.8 / `-jvm-default=enable` 验证，最终各包 0 错误。
4. 最后的 Gradle 编译修复了 4 个平台的声明冲突（属性 getter/setter 与显式方法同名）：
   - `ExpiringMap` 内部属性加 `@JvmField`；
   - `BlockUtil.VectorHelper` 字段加 `@JvmField`；
   - `SimpleConversation.CustomCanceller` 字段加 `@JvmField`；
   - 删除 `ChatPaginator` 重复的 `Int` 次构造器（`@JvmOverloads` 已生成）。
5. 最后用 JDK 8 toolchain 编译通过，`compileKotlin` 0 错误。

### 2.6 KDoc 规范化

参考 Kotlin 官方 KDoc 规范和 Javadoc 写作规则：

- KDoc 以 `/** ... */` 书写，正文使用 Markdown；块标签使用 `@param`、`@return`、`@throws`、`@see`、`@since`、`@author`、`@property`、`@constructor`。
- `{@link Foo#bar()}` → `[Foo.bar]`（或 `[label][Foo.bar]`），`{@code x}` → 反引号，`{@literal x}` → 文本，`{@value X}` → 反引号文本。
- HTML 转为 Markdown：`<p>`/`<br>` → 空行/换行，`<b>`/`<i>` → `**`/`*`，`<code>`/`<pre>` → 反引号/围栏代码，`<a>` → `[text](url)`，列表/实体也做转换。
- J2K 产生的 `@param <T>` 统一为 `@param T`，并删除 181 行孤立闭合标签/加粗残留；只有 6 处 `@param **` 根据实际类型参数修正为 `@param B`。
- KDoc 不支持 `@deprecated`，J2K 已生成 `@Deprecated("...")` 注解；重复的 Java `@Deprecated` 已清理。KDoc 正文里的 `*/`/`/*` 会转义为 HTML 实体，避免破坏注释结构。
- 统计：共处理 4,688 个 KDoc 块，规范化 759 个块（涉及 234 个文件）；重新扫描后 KDoc 内残留的 `{@link}`/HTML 标记为 **0**。
- 说明：普通 `/* ... */` 注释（非 Javadoc）和 `@Deprecated("...")` 的运行时提示字符串里仍保留 62 处 `{@link ...}` 等原文；它们不是 KDoc 文档注释，且会改变弃用提示的实际文本，因此本次只转换文档注释，未改动运行时消息字符串。

### 2.7 Kotlin 风格

- 去掉 4,333 个 `kotlin.*` 默认导入类型限定；二次清理又移除了剩余的 `kotlin.jvm.JvmOverloads`/`kotlin.jvm.Synchronized` 等默认导入限定，并为 `kotlin.concurrent.Volatile` 补充了 import。最终代码中仅剩 3 个文件（`Common`、`SerializeUtil`、`SimpleDatabase`）的 `kotlin.Array` 限定，用于避免被 `java.lang.reflect.Array`/`java.sql.Array` 遮蔽。
- 未做全量业务逻辑重写或 Kotlin 惯用法（DSL/扩展函数）重构；保留 Java 风格的 getter/setter 与静态工具类 `object`，以优先保证行为和 JVM 签名兼容。

### 2.8 冗余限定符与未使用 import 二次清理

构建通过后，按 IDE 的 `RemoveRedundantQualifierName`、`RedundantCompanionReference`、`KotlinUnusedImport` 检查语义，对整个项目又做了一轮清理：

1. **首轮 IDEA 自动清理**：使用 headless IntelliJ IDEA 2025.3.1 K2 检查器处理，274/277 个文件完成，修复 1,780 处冗余限定符、移除 65 条被判定为未使用的 import；`ReflectionUtil`、`model/FolderWatcher`、`model/PacketListener` 因检查器分析 `StackOverflowError` 而跳过，随后改用脚本处理。
2. **项目全限定名与 `.Companion` 清理**：对首轮未覆盖的文件/引用继续清理，共缩短 2,674 处项目 FQN、移除 496 处 `.Companion.`；另外缩短 71 处外部类型 FQN 并补充 22 个 import。
3. **自限定符清理**：对 `Owner.member` 形式的自限定符（含嵌套类型内部）再做多轮清理，并根据同名参数、局部变量、继承 getter 等遮蔽情况保留必要的限定符；最终剩余 41 处自限定符。
4. **误改修正**：自动清理存在少量误判，已根据原 Java 语义修复：
   - 恢复/补回 32 条仍被代码或 KDoc 使用、但被自动删除的 import；
   - 恢复被错误缩短后无法通过 Kotlin 内建类型访问的 `java.lang` 静态成员（如 `java.lang.Double.parseDouble`、`java.lang.Float.TYPE`、`java.lang.Enum.valueOf`，涉及 12 个文件）；
   - 修正事件类 `handlers` 的解析（实例 `getHandlers` 使用 `Companion.handlers`，伴随 `getHandlerList` 使用 `handlers`）、`Remain.getNMSClass` 的调用目标、`MinecraftVersion.setVersion` 中同名参数遮蔽的字段访问、`Remain.hasServerName` 的局部变量遮蔽访问，以及 `PacketListener.textComponentClass` 的局部变量遮蔽访问；修复 `SimpleEnchantment.Listener` 父类名遮蔽；
   - 删除最后 4 条未使用 import（3 条在首轮跳过的文件中，另 1 条为 `Common` 的 `java.util.Map.Entry`）。

最终状态（`final_audit.py` 统计）：

- 277 个 `.kt` 文件、88,872 行；import 2,681 行。
- 代码 + KDoc 引用审计：未使用 import **0**、重复/冲突 import **0**；5 条带反引号包名的 Towny import（Nation/Resident/Town/TownBlock/WorldCoord）也单独核对为已使用。
- `.Companion.` 引用：**0**。
- 仍保留：项目 FQN **4** 处（3 处 `top.brmc.devlib.model.Triple` 用于区分 Kotlin 默认 `Triple`，1 处根包 `MinecraftVersion` 用于区分同名的 `remain.nbt.MinecraftVersion`）；外部/`java.lang` FQN **77** 处（主要是 `java.lang` 包装类型静态成员/`TYPE`、`java.lang.reflect.Array` 等与 Kotlin 内建类型冲突的写法，以及 Bungee `ChatColor`、Factions `Faction`、log4j `Filter`、material `Bed` 等同名类冲突）；自限定符 **41** 处（同名参数/局部变量/继承 getter 遮蔽等）。
- KDoc 块与清理前逐块一致（4,688 块）；清理只修改代码限定符和 import，不修改 KDoc、注释或运行时字符串。

验证：多轮 `compileKotlin` 均 0 error；清理前后字节码的 `javap -p -c -s` 逐类比较未发现方法/字段/类/字符串符号引用差异（忽略 `INSTANCE`/`Companion` 单例接收者加载和常量池布局差异）；API 比较结果与清理前一致。

## 3. 构建配置

`build.gradle.kts`：

- 插件：`java-library`、`maven-publish`、`kotlin("jvm") version "2.2.0"`。
- `java.toolchain` 和 `kotlin.jvmToolchain` 使用 JDK 8；`compilerOptions.jvmTarget = JvmTarget.JVM_1_8`；`freeCompilerArgs.add("-jvm-default=enable")`。
- 依赖：
  - 项目依赖继续来自 `libs/`（`flatDir` + 按 `libs/_classpath_order.txt` 加载的 `localCompileClasspath`）；新增 `api("org.jetbrains.kotlin:kotlin-stdlib:2.2.0")`，`libs/kotlin-stdlib-2.2.0.jar` 已加入 `libs/`。
  - Kotlin Gradle 插件自身的编译器工具（`kotlin-build-tools-*` 等）不在 `libs/` 中，由 Gradle 缓存或 Maven Central 的 `org.jetbrains.*` 分组解析；该仓库未进入发布依赖，也不是业务依赖。
  - 移除 Lombok 的 `compileOnly` 和 `annotationProcessor` 声明。
- 保留原发布坐标 `top.brmc.devlib:PluginDevLib:6.10.1` 和 Maven publication；POM 中包含 `kotlin-stdlib:2.2.0`、SnakeYAML 1.33、datafixerupper 4.0.26 及原有插件 API 依赖，不含 Lombok。

新增/修改的配置文件：

- `gradle.properties`：`org.gradle.jvmargs=-Xmx4g`、`kotlin.daemon.jvmargs=-Xmx4g`（约 7.5 万行源码默认堆不足，首次编译曾 OOM）、`kotlin.code.style=official`。
- `jitpack.yml`：JDK 从 `openjdk21` 改为 `openjdk8`；JDK 8 下本地完整构建已通过。
- `README.md`、`docs/mcp-bridge-setup.md`：更新为 Kotlin 2.2.0 / JVM 1.8 / JDK 8 toolchain、`src/main/kotlin` 布局和 `libs` 说明。
- `libs/_classpath_order.txt`、`libs/_dependencies.txt`：更新注释说明 Kotlin stdlib 与 Lombok 移除。

## 4. 验证记录

在本机执行：

```text
gradlew.bat clean build --offline
→ BUILD SUCCESSFUL
gradlew.bat publishToMavenLocal --offline
→ BUILD SUCCESSFUL
```

也使用 `JAVA_HOME=C:\Program Files\Java\jdk8` 运行了完整 `clean build --offline`，**BUILD SUCCESSFUL**（Gradle 8.14.3 可在 JDK 8 下运行）。

冗余限定符/import 二次清理完成后，再次以 JDK 8 执行最终 `clean build --offline` 和 `publishToMavenLocal --offline`，均 **BUILD SUCCESSFUL**。

产物检查：

- 文件：`build/libs/PluginDevLib-6.10.1.jar`
- 大小：2,123,284 字节
- class 数：775
- JVM class major version：**52**（Java 8）
- 资源：`data.db` 存在；除 `top/...` 类外只有 `META-INF` 和 `data.db`，未打包 Paper API/SnakeYAML/其他依赖
- `compileKotlin`：**0 error**（仍有少量警告，主要是 Java API 弃用和 always-false 条件，不影响构建）
- 没有 Java 源文件；没有 Lombok 引用

KDoc 审计：

- 277 个 `.kt` 文件
- KDoc 内残留 Javadoc/HTML 标记：**0**
- KDoc 块：4,688 个；规范化 759 个；删除孤立闭合标签/加粗行 181 行
- 清理后 KDoc 块与清理前逐块比较：**4,688 块完全一致**；KDoc 引用所需的 import 已恢复

二次清理验证：

- 最终源码：277 个 `.kt` 文件、88,872 行；import 2,681 行，未使用/重复 import 0
- 剩余限定符：项目 FQN 4 处、外部/`java.lang` FQN 77 处、自限定符 41 处、`.Companion.` 0 处
- 与清理前 jar 做 `javap -p -c -s` 逐类对比：775 个类的方法/字段/类/字符串符号引用一致（允许 `INSTANCE`/`Companion` 单例接收者加载差异）；85 个类的原始反汇编因单例加载和常量池布局差异而文本不同
- API 比较结果与清理前一致（第 5 节）

## 5. Java API 兼容性报告

基线：`.tmp/api-baseline/PluginDevLib-6.10.1-java.jar`（592 个 class；public/protected API：316 个类、8,631 个成员、335 个带 `throws` 的成员）。工具：`.tmp/api-compat/api_compat.py`。

最终比较（`kotlin-cleanup-final`）：

- 报告：`.tmp/api-compat/reports/kotlin-cleanup-final/api-report.md`（JSON 同目录 `api-report.json`）
- 缺失类：**0**
- `throws` 缺失/新增：**0 / 0**
- 缺失成员：**41**
- breaking 合计：**2,280**（其中 member finality 2,194、class finality 45、member_removed 41）
- info：185（可见性放宽 100、finality 放宽 70、新增接口 13、类可见性 2）
- 新增：238 个类（多数为 Kotlin `$Companion`、`Kotlin` 辅助类等）、320 个已有类上的成员

缺失成员的构成：

- **26 个 public 无参构造器**：J2K 把纯静态工具/常量类转换为 Kotlin `object`（`ASCIIUtil`、`AnimationUtil`、`MinecraftVersion`、`JavaScriptExecutor`、`Replacer`、`Variables`、`CompEnchantment`、`CompEntityType`、`CompPotionEffectType`、`JsonItemStack`、`ChatInternals`、`NBTHandlers`、`NBTJsonUtil`、`FoConstants` 及其嵌套常量类、`SimpleLocalization` 的嵌套类等）。这些类在 Java 中原有隐式/显式 public 无参构造器。
- **9 处描述符差异**：`SimpleSettings`/`SimpleLocalization` 的 5 个 `Integer` 字段以及 `SimpleSettings.NOTIFY_UPDATES` 的 `Boolean` 字段改为 Kotlin 原始类型；2 个返回 `Boolean` 包裹类型的方法改为原始 `boolean`；`ReadWriteNBTList.remove(int)` 描述符随 Kotlin 集合接口映射变化。
- **4 个合成桥方法**：`Common$TimedCharSequence` 的 `charAt`/`length` 与 `NBTList` 的 `remove(int)`/`size()` 成为 Kotlin 映射/桥接方法；另有 2 个 NBT 集合方法（`ReadWriteNBTCompoundList.remove`、`ReadableNBTList.size`）以 Kotlin `MutableList` 继承方法形式存在。

已保留的关键兼容点：

- `@JvmStatic` 保留静态方法，`@JvmField` 保留静态字段；无缺失类、无 `throws` 差异。
- `Common`/`Valid` 改为 `open class + companion object`，恢复 `CommonCore`/`ValidCore` 继承和 Java 静态访问。
- 3 处可见性回归已恢复（`MenuPagged.onMenuClick(Player, int, ItemStack)`、`Variable.onSave`、`DiskRegion.onSave` 为 public）。
- `Menu`/`MenuContainer` 通过 `@JvmOverloads` 恢复被丢失的 protected 构造器；`MathUtil.average(Double...)`、`CompEquipmentSlot.applyArmor(..., Double?, Set)` 恢复装箱参数描述符。

已知差异与后续选择：

- **finality**：Kotlin 类/方法默认 final，普通 `@JvmStatic` 生成的静态包装方法默认 final，因此 Java 基线中非 final 的类/方法会变成 final（上面的 2,239 条 finality breaking）。编译修复阶段已按原 Java finality/继承需求为需要的类、构造器和方法加了 `open`；其余为保持 Kotlin 默认 final 风格未批量 open。若需要严格保持 Java 继承能力，应在后续做一次 API finality 清理（类、方法、静态包装方法统一 open/对 final Java 声明保持 final）。
- utility 类的 public 构造器：如需严格保持，可将相关 `object` 转回 `class + companion object`（会扩大改动面）。
- 少数装箱字段/方法及 Kotlin 集合/CharSequence 桥接方法：受 Kotlin 类型映射限制或会引发大量调用方连锁，本次未强制恢复。

建议在把本库作为纯 Java 二进制替代品发布前，按上面的 API 报告决定是否执行 finality 与构造器兼容清理；当前版本已保证项目自身 Kotlin 编译、JVM 1.8 产物、Java 静态调用与字段访问、原有发射式/插件 API 调用链的常用路径。

## 6. 参考资料

- TabooLib 文档：<https://taboolib.maplex.top/>；仓库：<https://github.com/TabooLib/taboolib>
- Kotlin KDoc 规范：<https://kotlinlang.org/docs/kotlin-doc.html>
- Calling Kotlin from Java：<https://kotlinlang.org/docs/java-to-kotlin-interop.html>
- Javadoc 写作规范参考：<https://www.cnblogs.com/xt0810/p/3630996.html>
- J2K 转换工具报告与复现：`.tmp/j2k-report.md`、`.tmp/j2k-plugin/`
- 修复过程错误清单与工具：`.tmp/agent-errors/`、`.tmp/tools/`
- 冗余限定符/import 清理工具、日志与统计：`.tmp/kotlin-cleanup/`（首轮 IDEA 检查器报告为 `report.md`；最终数值以本文件 2.8/4 节为准）

## 7. 说明

- 未执行任何 git 操作或推送。
- 未运行服务器集成测试（项目没有测试源）；验证以 Gradle 编译/打包、Maven 本地发布、KDoc 扫描、API 字节码比较和限定符清理后的符号引用比较为主。
- 构建依赖需要本机有 JDK 8（Gradle 8.14.3 自身也可在 JDK 8 下运行）；Kotlin 工具链首次解析需要 Gradle 缓存或访问 Maven Central 的 `org.jetbrains.*` 分组。
