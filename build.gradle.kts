import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `java-library`
    `maven-publish`
    kotlin("jvm") version "2.2.0"
}

group = "top.brmc.devlib"
version = "6.10.1"

base {
    archivesName.set("PluginDevLib")
}

description = "Minecraft PaperServer 高级插件开发框架"

repositories {
    flatDir {
        dirs("libs")
    }
    // Kotlin Gradle 插件的编译工具（编译器、脚本运行时等）不在 libs/ 中，
    // 由 Gradle 缓存/中央仓库提供；项目自身的编译与运行时依赖仍全部来自 libs/。
    mavenCentral {
        content {
            includeGroupByRegex("org\\.jetbrains(\\..*)?")
        }
    }
}

val paperApiVersion = "1.21.11-R0.1-SNAPSHOT"
val snakeYamlVersion = "1.33"
val kotlinVersion = "2.2.0"

// 本地获取\libs文件夹中依赖库
val libsDirectory = layout.projectDirectory.dir("libs")

// 部分插件 jar 内置了旧版依赖库（例如 DiscordSRV 内置 SnakeYAML，BentoBox 内置 Gson）。
// 请按 _classpath_order.txt 中记录的 Gradle 原始解析顺序加载，避免这些内置类
// 覆盖本项目编译时使用的版本。新增的 jar 会按名称稳定排序追加到末尾。
val localJarOrder = libsDirectory.file("_classpath_order.txt").asFile
    .readLines()
    .map { it.trim() }
    .filter { it.isNotEmpty() && !it.startsWith("#") }
    .distinct()
val localJars = libsDirectory.asFile.listFiles { file -> file.isFile && file.extension == "jar" }
    ?.toList()
    .orEmpty()
val localJarsByName = localJars.associateBy { it.name }
val orderedLocalJars = localJarOrder.mapNotNull { localJarsByName[it] } +
    localJars.filter { it.name !in localJarOrder }.sortedBy { it.name }
val localCompileClasspath = files(orderedLocalJars)

dependencies {
    // 所有编译期依赖（包括传递依赖）均为 libs/ 下的本地 jar。
    // 下方显式声明的坐标仍通过 flatDir 从 libs/ 解析；保留它们是为了让
    // 发布的 POM/Gradle 元数据继续声明这些 API 依赖。
    compileOnly(localCompileClasspath)

    compileOnly("org.apache.logging.log4j:log4j-core:2.26.1")

    // Kotlin 标准库随框架发布，使用方运行时需要。
    api("org.jetbrains.kotlin:kotlin-stdlib:$kotlinVersion")

    api("org.yaml:snakeyaml:$snakeYamlVersion")
    api("com.mojang:datafixerupper:4.0.26")

    // Paper API（Maven 中为 provided 作用域）
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")

    // brmc 保证可用的插件依赖仓库。
    // 这些依赖在 Maven 中属于 compile 作用域，因此在这里使用 api。
    val brmcPlugins = mapOf(
        "AuthMe" to "5.7.0-SNAPSHOT-b2658",
        "BentoBox" to "3.13.0",
        "CitizensAPI" to "2.0.42-SNAPSHOT-20260404",
        "CMIAPI" to "9.7.14.3",
        "DiscordSRV" to "1.30.4",
        "EssentialsX" to "2.22.0-dev+93-1038b3a",
        "Factions" to "3.3.3",
        "FactionsUUID" to "4.5.0-SNAPSHOT",
        "MassiveCore" to "3.3.3",
        "mcMMO" to "2.2.050-SNAPSHOT",
        "MultiverseCore" to "5.6.0",
        "MythicMobs" to "5.11.2",
        "NuVotifier" to "2.7.3",
        "PlaceholderAPI" to "2.12.2",
        "ProtocolLib" to "5.4.1-SNAPSHOT-1257506",
        "Residence" to "6.0.1.6",
        "SimpleClans" to "2.19.2",
        "Towny" to "0.102.0.13",
        "TownyChat" to "0.120",
        "Vault" to "1.7.3",
        "WorldEdit" to "7.4.2",
        "WorldGuard" to "7.0.16-SNAPSHOT+2351-6b994f0",
    )
    brmcPlugins.forEach { (artifactId, dependencyVersion) ->
        api("org.mineacademy.plugin:$artifactId:$dependencyVersion")
    }
}

// 保持原始直接依赖的版本固定。本地 jar 使用这些版本；
// 即使以后重新加入远程仓库，也不会发生版本漂移。
// YamlConfig 的旧版构造器需要 SnakeYAML 1.33 才能编译。
configurations.configureEach {
    resolutionStrategy {
        force("io.papermc.paper:paper-api:$paperApiVersion")
        force("org.yaml:snakeyaml:$snakeYamlVersion")
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(8)
    }
}

kotlin {
    jvmToolchain(8)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
        // 在接口中生成真正的 default 方法，方便 Java 调用方直接实现框架接口。
        freeCompilerArgs.add("-jvm-default=enable")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])

            pom {
                name.set("PluginDevLib")
                description.set("Minecraft PaperServer 高级插件开发框架")
            }
        }
    }
}
