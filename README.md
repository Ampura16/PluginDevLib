<a href="https://bit.ly/3GHdIQI">
  <img src="https://i.imgur.com/AeprAug.jpg" />
</a>

[![](https://jitpack.io/v/Ampura16/PluginDevLib.svg)](https://jitpack.io/#Ampura16/PluginDevLib)


[![Ask DeepWiki](https://deepwiki.com/badge.svg)](https://deepwiki.com/Ampura16/PluginDevLib)

> 本文件为 [README.md](README.md) 的中文译文。

让 Minecraft 插件开发更快：省去样板代码，让你专注于实现创意，而不是与受限的 Spigot/Bukkit/Paper API 纠缠。

主要特性包括：

- Folia、Bukkit/Spigot/Paper 支持（1.8.8 - 26.1）- 自动版本适配（即：调用一个方法即可在所有 Minecraft 版本上发送标题/动画数据包）
- GUI 菜单 API
- 无需 plugin.yml 的高级命令
- 支持注释、可自动更新的配置文件
- 自动化的第三方库支持：数据包、Discord、Citizens、Towny 等
- 省时的封装：数据库（flatfile SQL、HikariCP、MySQL）、全息 API、自定义物品与头颅 API，等等！

自 2013 年以来，成千上万的服务器运行在 PluginDevLib 之上。它久经沙场，已在 ChatControl、Boss、CoreArena、Confiscate、AutoPlay、Puncher、Winter、AnimeX 等插件中得到验证。

## 请完整阅读快速入门——其中有一个额外步骤，遗漏会导致插件损坏

# 快速入门

**新内容**：观看这个安装 PluginDevLib 的视频教程：https://www.youtube.com/watch?v=gXbZnKYE7ww

1. 使用 Maven/Gradle 引入 PluginDevLib（见下文“引入”一节）。
2. **重要——切勿遗漏**：配置 shading，只包含 PluginDevLib 和你需要的库，否则我们的所有依赖都会被打进你的 jar！示例用法[见此链接](https://github.com/kangarko/PluginTemplate/blob/master/pom.xml#L130)。
3. 把“**extends JavaPlugin**”改为“**extends SimplePlugin**”（我们需要它来自动注册各类组件和监听器）
4. 把 **onEnable()** 改为 **onPluginStart()**，把 **onDisable()** 改为 **onPluginStop()**（这两个方法由我们占用以执行内部逻辑）
5. 如果你在插件主类中使用了 **static getInstance()** 方法，把它改为返回 **(T) SimplePlugin.getInstance()**（其中 T 是你的插件类）。如果你在类中保存了插件实例（如 `myPlugin = this`，请删除它）。

示例插件见 [PluginTemplate](https://github.com/kangarko/plugintemplate)。

关于如何使用本库的完整教程是我们 Project Orion 培训课程的一部分，见[这里](https://mineacademy.org/project-orion)

如果你只想快速上手 Minecraft 插件开发，[看看这个 gist](https://gist.github.com/kangarko/456d9cfce52dc971b93dbbd12a95f43c)。

## 本地构建（Gradle）

本仓库使用 Gradle（Kotlin DSL）构建，源码语言为 **Kotlin 2.2.0**，字节码目标为 **JVM 1.8**，使用 JDK 8 toolchain 编译，并编译依赖 Paper API `1.21.11-R0.1-SNAPSHOT`。Gradle 8.14.3 自身也可在 JDK 8 下运行（已用 Temurin 1.8.0_492 验证 `clean build`）。源码位于 `src/main/kotlin/top/brmc/devlib/**`。

```bash
./gradlew build
```

Windows 下使用 `gradlew.bat build`。产物位于 `build/libs/PluginDevLib-6.10.1.jar`。如需安装到本地 Maven 仓库，可执行 `./gradlew publishToMavenLocal`。

项目自身的编译与运行依赖全部来自 `libs/`；Kotlin Gradle 插件自身所需的编译器工具（`kotlin-build-tools` 等）由 Gradle 缓存或 Maven Central 的 `org.jetbrains.*` 分组解析，不会进入发布产物。请保留 `libs/_classpath_order.txt`：构建会按其中的顺序加载 jar，避免插件包内嵌的旧库覆盖编译依赖。迁移或发布项目时需一并带上整个 `libs/` 目录（含 Kotlin 标准库 `kotlin-stdlib-2.2.0.jar`）。

字节码目标为 Java 8 是为了兼容较低版本的 Java 8 运行环境；由于编译依赖 Paper API `1.21.11-R0.1-SNAPSHOT`，在 Paper 1.21.11 上运行时仍需要 Java 21。

## 引入

我们使用 JitPack 为你自动编译并托管最新版 PluginDevLib。用 Maven 安装 PluginDevLib 时，打开你的 pom.xml，找到 `<repositories>` 一节，把下面的仓库加进去：

```xml
<repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
</repository>
```

然后找到 pom.xml 的 `<dependencies>` 一节，把下面这段加进去。把其中的 "REPLACE_WITH_LATEST_VERSION" 替换为最新版本号，版本号见：https://github.com/Ampura16/PluginDevLib/releases

```xml
<dependency>
    <groupId>com.github.Ampura16</groupId>
    <artifactId>PluginDevLib</artifactId>
    <version>REPLACE_WITH_LATEST_VERSION</version>
</dependency>
```

## Shading（重要！）

先看上面快速入门指南的第 2 步。

PluginDevLib 自带了一些可直接使用的插件 API（如 WorldEdit 等），方便你写代码时直接调用，而无需自己再把它们作为依赖引入。

Maven 有个限制：如果你没有正确配置 maven-shade-plugin 的 includes，这些插件最终会被打进你的插件 .jar 文件。

如果你是新手，只需复制粘贴下面这段，放到 pom.xml 的 `<plugins>` 一节里（如果已经有这样的一节，先删掉）。

**记得把下面的 your.plugin.main.package 换成你自己的包名。**

如果你想把某个依赖编译进你的 jar，先通过 `<dependency>` 正常引入它，把 scope 设为 "compile"，再把它 include 进来。你可以直接复制 `<include>` 改成你的依赖。

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-shade-plugin</artifactId>

    <!-- 把 version 改为最新版，见
         https://mvnrepository.com/artifact/org.apache.maven.plugins/maven-shade-plugin -->
    <version>3.5.1</version>
    <executions>
        <execution>
            <phase>package</phase>
            <goals>
                <goal>shade</goal>
            </goals>
        </execution>
    </executions>
    <configuration>
        <createDependencyReducedPom>false</createDependencyReducedPom>
        <artifactSet>
            <includes>
                <!-- 重要：这能确保只有 PluginDevLib 被打进你的 jar。如果你还有
                     其他需要编译进来的依赖，为每一个复制一行。

                     只在这里添加你希望包含进 PLUGIN.JAR 的库
                     -->
                <include>com.github.Ampura16:PluginDevLib*</include>
            </includes>
        </artifactSet>
        <relocations>
            <!-- 把 PluginDevLib 搬到你自己包下的 “lib” 子包，防止冲突。-->
            <relocation>
                <pattern>top.brmc.devlib</pattern>
                <shadedPattern>your.plugin.main.package.lib</shadedPattern>
            </relocation>
        </relocations>
    </configuration>
</plugin>
```

更多信息，包括如何在 Maven 之外的工具中使用 PluginDevLib，请访问：https://jitpack.io/#Ampura16/PluginDevLib/

# 兼容性

我们致力于提供广泛的兼容层，让 1.8.8 到最新版的 Minecraft 版本都能正常工作。

PluginDevLib 支持 Spigot、Paper、Folia 及大多数分支服务端。

# 许可信息

© MineAcademy.org

---

<i>Dave Thomas，OTI 创始人，Eclipse 战略教父：</i>

<i>整洁的代码可以被原作者之外的开发者阅读和改进。它有单元测试和验收测试，有有意义的命名，做一件事只提供一种方式而不是多种。它的依赖最少且显式声明，并提供清晰精简的 API。代码应当是可读的，因为取决于语言，并非所有必要信息都能仅用代码清晰表达。</i>
