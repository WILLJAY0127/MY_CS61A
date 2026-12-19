---
title: Gradle 学习路线与甄选（像 Docker/Spring 那样从官方开始）
tags:
  - 类型/方法
  - 领域/Java
  - 领域/学习方法
  - 场景/个人项目
  - 状态/进行中
created: 2026-12-12
updated: 2026-12-12
status: 进行中
---

# Gradle 学习路线与甄选

> **一句话结论**：Gradle 的官方入口现在**全部收敛在 docs.gradle.org 的 User Manual 里**（guides.gradle.org 时代已结束），分 Beginner / Intermediate / Advanced 三条轨道。你只要走 **Beginner 全量 + Intermediate 里与 Java/Spring 相关的 4 节**，约 3~4 小时，就能把「构建一个 Spring Boot 应用」这件事搞明白。**但有一个先决决策必须先做：你当前是 JDK 1.8，而 Gradle 9.x 要求 JDK 17+ 才能运行——要么升 JDK 17 走 9.x，要么留在 8.x。** 没有第三条路，先定这个再动手。

## 一、先认门（2026-12-12 逐页验证）

官方现在只有一个入口：[Getting Started](https://docs.gradle.org/current/userguide/getting_started.html)，下面按角色分三条轨道。**这就是「每天一站」的素材库**，对应 Docker 的 learn/content、Spring 的 Guides。

| 官方入口 | 是什么 | 对应 Docker/Spring | 你走不走 |
| --- | --- | --- | --- |
| [Gradle for Software Engineers](https://docs.gradle.org/current/userguide/getting_started.html#gradle_for_software_engineers)（Beginner） | ①「Learn how to run Gradle Builds」10 节 / 25min，建心智模型；②「Beginner Gradle Tutorial」6 步 / 55min，动手 | 对应 Docker 入门路径 / Spring 第 1 站 | **全走** |
| [Gradle for Build Engineers](https://docs.gradle.org/current/userguide/getting_started.html#gradle_for_build_engineers)（Intermediate） | ①「Learn how to write Gradle scripts」8 节 / 35min；②「Intermediate Tutorial」7 步 / 65min | 对应 Spring 第 2 站（搞懂容器） | **只走与 Java/Spring 相关的 4 节**，其余按条件 |
| [Gradle for Plugin Developers](https://docs.gradle.org/current/userguide/getting_started.html#gradle_for_plugin_developers)（Advanced） | 写自定义插件并发布 | — | **现在别碰** |
| [Gradle User Manual](https://docs.gradle.org/current/userguide/userguide.html) | 手册/reference，按主题查 | 对应 Docker Manuals / Spring Reference | **只查不读** |
| [Compatibility Matrix](https://docs.gradle.org/current/userguide/compatibility.html) | Gradle ↔ JDK ↔ Kotlin ↔ Android 的兼容表 | — | **先读这一张表**（见下节） |

> 注意：老资料里大量出现的 `guides.gradle.org` 已经不再是独立站点，内容都迁进了 User Manual。**别再去 guides.gradle.org 找东西**，会看到过期页面。

## 二、版本与 JDK：先对齐，再动手（这步最容易翻车）

这是你学 Gradle 之前**唯一必须先做的决策**，不然后面每一步都报错。

| 项 | 官方当前状态（[Compatibility Matrix](https://docs.gradle.org/current/userguide/compatibility.html) + [Install](https://gradle.org/install/)） | 对你的影响 |
| --- | --- | --- |
| 当前主线 | **Gradle 9.x**（写作时 install 页显示 9.5.1，release notes 已到 9.9.0，小版本在快速滚动，以 Matrix 为准） | 用 Wrapper 锁定版本，别纠结小版本号 |
| **运行 Gradle 所需 JDK** | **Gradle 9.x：JDK 17 ~ 27**；Gradle 8.x：JDK 8 ~ 24；Gradle 7.x 及以下：JDK 8 起 | **你现在是 JDK 1.8，跑不了 9.x** |
| 编译目标 JDK | JDK 6 及以上都能编译（用 [Java Toolchains](https://docs.gradle.org/current/userguide/toolchains.html) 指定），与「运行 Gradle 的 JDK」解耦 | 即使升了 JDK 17 跑 Gradle，仍可编译出 Java 8 字节码 |
| 执行测试 | JVM 8 及以上 | 同左 |

### 两条路，选一条（别混）

**路线 A（推荐）：升 JDK 17 + 用 Gradle 9.x**

- 理由：你的 [Spring 学习路线](Spring学习路线甄选.md) 已经定了基线是 **Spring Boot 4.x / Java 17**，starter-kit 用的也是 `temurin:17`。Gradle 9.x 是当前主线，Kotlin DSL、build cache、toolchain 支持都是最新的。
- 做法：本机装 JDK 17（运行 Gradle 用），项目里用 toolchain 指定 `languageVersion = JavaLanguageVersion.of(8)` 编译目标。**一个 JDK 17 既能跑 Gradle 又能交叉编译 Java 8**，不需要装两个 JDK。
- 代价：要先装 JDK 17（10 分钟）。

**路线 B：留在 JDK 1.8 + 用 Gradle 8.x**

- 理由：你现在所有项目都跑在 Java 8 上，暂时不想动 JDK。
- 做法：用 Wrapper 把 Gradle 锁在 **最新的 8.x**（查 Matrix 确认 8.x 末班车版本），它能在 JDK 8 上运行。
- 代价：用不到 9.x 的新特性；以后升 Spring Boot 4.x 时还得再迁一次。**技术债明确，知道就行**。

> 如果你近期要做 Spring Boot 4.x 项目，直接走路线 A，省一次迁移。判断依据：**你的下一个项目用哪个 JDK，Gradle 就跟哪个 JDK 对齐**。

### 顺手做：用 Wrapper，别装本机 Gradle

官方 [Install 页](https://gradle.org/install/) 第一句就是：**只要项目里有 `gradlew` / `gradlew.bat`，就不需要装 Gradle**。

- 新项目：`gradle init` 一次（或 start.spring.io 生成带 Gradle 的项目），它会生成 Wrapper 文件并提交进仓库。
- 之后所有人（包括 CI、三个月后的你）都用 `./gradlew <task>`，**版本被锁在 `gradle/wrapper/gradle-wrapper.properties` 里**，不会因为谁本机装了不同版本而炸。
- 本机只需满足「JDK 版本达标」这一个前提。这是比 Maven 省心的地方。

## 三、这条路线的终点（先定验收，再排内容）

学 Gradle 不是为了「会抄 build.gradle」，是能回答这 5 个问题。答不上来，教程看再多也只是会复制粘贴。

| # | 问题 | 怎么自证（都有可执行的办法） |
| --- | --- | --- |
| 1 | `build.gradle.kts` 里的代码，什么时候执行？ | 写一行 `println("配置阶段")` 到脚本顶层，再写一个 `tasks.register("x") { doLast { println("执行阶段") } }`，跑 `./gradlew x`，看两句打印的先后 |
| 2 | 依赖为什么不能全写 `implementation`？`api` / `compileOnly` / `runtimeOnly` 差在哪？ | 建两个模块 A、B，A 用 `api` 暴露一个依赖、B 只引 A，看 B 能不能直接用 A 的传递依赖；换成 `implementation` 再看 |
| 3 | `./gradlew build` 凭什么比 `mvn package` 快？ | 同一个项目跑两次 `./gradlew build --build-cache`，第二次看 `BUILD SUCCESSFUL` 里每个 task 的 `UP-TO-DATE` / `FROM-CACHE` 标记 |
| 4 | 我要在 JDK 17 上跑 Gradle、但编译出 Java 8 字节码，怎么配？ | 在 `build.gradle.kts` 里配 `java { toolchain { languageVersion = JavaLanguageVersion.of(8) } }`，跑 `./gradlew -q javaToolchains` 看它识别到的 JDK |
| 5 | 构建失败了，怎么知道挂在哪个 task、为什么？ | `./gradlew build --scan`（或失败后看 console），用 `--stacktrace` / `--info` 定位；知道 `tasks` / `dependencies` 这两个诊断 task |

## 四、主线站点（Beginner 全量 + Intermediate 4 节）

### 第 1 站：建心智模型（25 分钟，必读）

就是 Beginner 轨道的「Learn how to run Gradle Builds」10 节。**这是地基，别跳**——Gradle 的所有「反直觉」都来自这里（生命周期、task 图、增量构建）。

| 节 | 官方链接 | 为什么必读 |
| --- | --- | --- |
| Core Concepts | https://docs.gradle.org/current/userguide/gradle_basics.html | project / task / build 的基本词汇 |
| Wrapper Basics | https://docs.gradle.org/current/userguide/gradle_wrapper_basics.html | 为什么别装本机 Gradle |
| Command Line Interface Basics | https://docs.gradle.org/current/userguide/command_line_interface_basics.html | `tasks` / `--help` / `--dry-run`，日常高频 |
| Settings File Basics | https://docs.gradle.org/current/userguide/settings_file_basics.html | `settings.gradle.kts` 是干嘛的（初始化阶段） |
| Build Files Basics | https://docs.gradle.org/current/userguide/build_file_basics.html | 构建脚本结构 |
| Dependencies Basics | https://docs.gradle.org/current/userguide/dependency_management_basics.html | configuration 概念 |
| Tasks Basics | https://docs.gradle.org/current/userguide/task_basics.html | task 是 Gradle 的原子单位 |
| Incremental Builds & Build Caching | https://docs.gradle.org/current/userguide/gradle_optimizations.html | **Gradle 比 Maven 快的核心原因** |
| Plugins Basics | https://docs.gradle.org/current/userguide/plugin_basics.html | `plugins {}` 块 |
| Build Scan | https://docs.gradle.org/current/userguide/build_scans.html | `--scan` 排障可视化（免费） |

**产出**：能用自己的话讲清「初始化 → 配置 → 执行」三阶段，以及为什么脚本顶层的 `println` 在 `--dry-run` 时也会执行。

### 第 2 站：动手跑一遍（55 分钟，必做）

Beginner 轨道的「Beginner Gradle Tutorial」6 步。**别光看，跟着敲**——它用 `gradle init` 生成一个 Java 应用，一路跑到启用 build cache。

| 步 | 官方链接 |
| --- | --- |
| 1. Initializing the Project | https://docs.gradle.org/current/userguide/part1_gradle_init.html |
| 2. Running Tasks | https://docs.gradle.org/current/userguide/part2_gradle_tasks.html |
| 3. Understanding Dependencies | https://docs.gradle.org/current/userguide/part3_gradle_dep_man.html |
| 4. Applying Plugins | https://docs.gradle.org/current/userguide/part4_gradle_plugins.html |
| 5. Exploring Incremental Builds | https://docs.gradle.org/current/userguide/part5_gradle_inc_builds.html |
| 6. Enabling the Cache | https://docs.gradle.org/current/userguide/part6_gradle_caching.html |

**产出**：本机一个 `gradle init` 出来的 Java 项目，`./gradlew build` 通过，第二次构建命中 `FROM-CACHE`。**这个项目可以直接当你后面 Spring Boot 项目的构建试验田**。

### 第 3 站：补 Java/Spring 真正用到的 4 节（约 1 小时，必读）

Beginner 教程用的是普通 Java 应用。你要做 Spring Boot，还需要 Intermediate 轨道里的这 4 节，其余跳过：

| 节 | 官方链接 | 为什么现在就要 |
| --- | --- | --- |
| Build Lifecycle | https://docs.gradle.org/current/userguide/build_lifecycle_intermediate.html | 不读会把代码写错阶段（顶层 vs `doLast`），这是最高频的 Gradle 坑 |
| Working With Plugins | https://docs.gradle.org/current/userguide/plugins_intermediate.html | Spring Boot 就是靠 `org.springframework.boot` 插件，得懂插件怎么生效 |
| Java Toolchains | https://docs.gradle.org/current/userguide/toolchains.html | **你 JDK 1.8 的核心解法**：跑 Gradle 用 17，编译目标用 8 |
| Declaring Dependencies（Java 相关） | https://docs.gradle.org/current/userguide/dependencies_intermediate.html | `implementation` / `api` / `compileOnly` 选错会导致依赖泄漏或编译失败 |

> 读法：**只看每节开头的解释和 Example 段，然后去改你第 2 站的项目验证**。Intermediate 是给 build engineer 写的，逐字读会耗掉一周，按需翻。

**产出**：把第 2 站的项目改成「JDK 17 跑 Gradle + toolchain 编译 Java 8」，并加一个 Spring Boot 依赖看插件怎么把它打成可执行 jar。

## 五、甄选：必做 / 按条件 / 别碰

### 必做（下限，不能再少）

第 1 站 10 节 + 第 2 站 6 步 + 第 3 站 4 节，合计约 2.5~3 小时。**这是「能独立构建一个 Spring Boot 应用」的下限**。

外加一个**环境必做项**（国内用户，不做会卡到怀疑人生）：

- 配国内 Maven 镜像加速。在 `~/.gradle/init.gradle.kts`（全局）或项目的 `settings.gradle.kts` 里把 `mavenCentral()` 换成阿里云镜像。首次构建下载依赖从几十分钟降到几分钟。链接：阿里云云效 Maven 仓库 `https://maven.aliyun.com/repository/public`。配置方法查 [Declaring Repositories](https://docs.gradle.org/current/userguide/declaring_repositories.html) 的 Examples 段。

### 按条件（有需求再看，每节 15~30 分钟）

| 内容 | 官方链接 | 什么条件下看 |
| --- | --- | --- |
| Spring Boot Gradle Plugin 参考 | 从 https://docs.spring.io/spring-boot/ 进 Reference 搜「Gradle Plugin」 | 真的开始打 Spring Boot 包、配分层 jar / 原生镜像时 |
| Multi-Project Builds | https://docs.gradle.org/current/userguide/multi_project_builds_intermediate.html | 你的项目拆出第二个模块（如 api 模块 + impl 模块）时 |
| Version Catalog（`libs.versions.toml`） | https://docs.gradle.org/current/userguide/platforms.html | 多模块或依赖超过 10 个，想集中管版本号时 |
| JVM Test Suite 插件 | https://docs.gradle.org/current/userguide/jvm_test_suite_plugin.html | 要把单元测试 / 集成测试分套件跑时 |
| Maven Publish 插件 | https://docs.gradle.org/current/userguide/publishing_maven.html | 要把自己的库发布到私服 / Maven Central 时 |
| Groovy DSL 迁移/对照 | https://docs.gradle.org/current/userguide/groovy_dsl.html | 接手一个老的 `build.gradle`（Groovy）项目，要读懂时 |
| Kotlin DSL 参考 | https://docs.gradle.org/current/userguide/kotlin_dsl.html | 写 `build.gradle.kts` 遇到语法问题时查，**不需要系统学 Kotlin**（见下） |

### 别碰（附「什么时候再回来」）

| 内容 | 为什么现在别碰 | 什么时候回来 |
| --- | --- | --- |
| Advanced 轨道（自定义插件开发、发布插件） | 你现在是「用构建」，不是「做构建工具」；学了没地方验证 | 真的要写团队内部构建插件、或为开源项目贡献插件时 |
| Develocity（原 Gradle Enterprise）商业功能 | Build Scan 免费版够用，企业级缓存/分析是付费的 | 团队规模上来、有构建性能瓶颈需要数据时 |
| Composite Builds | 解决「多仓库联调」，单仓项目用不上 | 同时改多个互相依赖的仓库时 |
| 远程 Build Cache 节点搭建 | 单机开发用本地 cache 就够，远程节点是团队基建 | 团队 CI 要共享缓存时 |
| 系统学 Kotlin 语言 | Kotlin DSL 只用到很薄的一层：`plugins {}`、`dependencies {}`、`tasks {}`、`java {}` 几块配置块，语法接近 Java | 要写 Kotlin 业务代码时另开坑，别因为 build 脚本去学 Kotlin |
| Gradle 1.x/2.x/3.x 的教程和博客 | 语法和 API 已变，`compile` 等配置早已废弃，看了会写错 | 永远不看。看到 `compile`、`testCompile` 这种写法直接关掉 |
| Maven 全面迁移指南 | 除非真要把 ai-lab / ms-lab 的 pom.xml 迁过来，否则是无的放矢 | 决定把某个现有 Maven 项目迁到 Gradle 时 |

**判断法**：一个 Gradle 主题值不值得现在学，只问一句——**我今天这个项目里，有没有一个能跑起来验证它的地方？** 没有，就归到「别碰」。

## 六、排期（别一次开四条线）

你手上已经有：部署 A~D、Linux 运维、Spring、架构书、JVM 书。Gradle 这条**只做第 1、2、3 站**，约 3 小时，一个晚上 + 一个周末上午搞定；第 3 站的 Spring Boot 部分等你真正生成 Spring Boot 项目时顺手做。

| 方案 | 内容 | 适合 |
| --- | --- | --- |
| **推荐：最小版** | 第 1 站 + 第 2 站，约 1.5 小时，一晚完成 | 现在。先把「Gradle 是什么、怎么跑」建起来 |
| 完整版 | 加第 3 站 4 节，约 3 小时 | 开始写 Spring Boot 项目前 |
| 迁移版 | 把 `AI/副线与参考/ai-lab` 的一个模块从 Maven 迁到 Gradle | 想练手、且那个模块近期要改时；否则别为迁移而迁移 |

**和项目合流**：用 [start.spring.io](https://start.spring.io/) 生成项目时，**构建工具选 Gradle - Kotlin**（别选 Maven，也别选 Groovy，除非你要维护老项目）。这样你的 Spring 学习路线第 1 站产出，直接就是一个 Gradle 项目，两条线合流，不重复造练习。

## 七、验收标准

- [ ] 能不看文档，用 `start.spring.io` 生成一个 Gradle（Kotlin DSL）的 Spring Boot 项目，`./gradlew bootRun` 起来
- [ ] 能说出 Gradle 三大生命周期（initialization / configuration / execution），并解释为什么脚本顶层的 `println` 在 `--dry-run` 时也会执行
- [ ] 能解释 `implementation` / `api` / `compileOnly` / `runtimeOnly` 的区别，并在一个两模块项目里验证 `api` 会传递、`implementation` 不会
- [ ] 能配 Java toolchain，让 Gradle 跑在 JDK 17、编译目标为 Java 8（如果选了路线 A）；或确认 Wrapper 锁在 8.x 能在 JDK 8 上跑（路线 B）
- [ ] 同一个项目跑两次 `./gradlew build --build-cache`，第二次大部分 task 显示 `UP-TO-DATE` 或 `FROM-CACHE`，并能说清两者区别
- [ ] 构建失败时，会用 `./gradlew <task> --stacktrace --info` 和 `--scan` 定位到具体 task 和原因
- [ ] 配好国内镜像，首次构建不卡在下载依赖（记录首次构建耗时）
- [ ] 知道 Wrapper 是什么、为什么要提交 `gradlew` / `gradle-wrapper.properties` 进仓库

## 八、与其他计划的关系

- **与 Spring 学习路线**：Spring 甄选里第 1 站用 `mvn spring-boot:run`。你可以**把那条命令换成 `./gradlew bootRun`**，Spring 内容不变，Gradle 顺手练了——一石二鸟，不额外花时间。
- **与部署计划**：部署阶段 A 的 `backend.Dockerfile` 多阶段构建，Gradle 项目的 build 阶段就是 `./gradlew build`，产物是 `build/libs/*.jar`，接进 Dockerfile 即可。Gradle 的缓存层（`~/.gradle`）可以挂载到 Docker build cache，加速镜像构建——这是阶段 C 的优化点。
- **与 JVM 书**：你在读《深入理解 JVM》，Gradle 的 daemon 本身就是一个长驻 JVM 进程（`gradle.properties` 里可调 JVM 参数），`./gradlew --status` 能看到 daemon 状态。这是个顺手的观察点，但不专门学。

## 九、参考（链接 + 访问日期）

- Gradle Getting Started（三条轨道总入口）：https://docs.gradle.org/current/userguide/getting_started.html
- Gradle User Manual（手册，按主题查）：https://docs.gradle.org/current/userguide/userguide.html
- Compatibility Matrix（Gradle ↔ JDK 兼容，先读这张表）：https://docs.gradle.org/current/userguide/compatibility.html
- Gradle Installation + Wrapper 说明：https://gradle.org/install/
- Java Toolchains（JDK 17 跑 Gradle + 编译 Java 8 的解法）：https://docs.gradle.org/current/userguide/toolchains.html
- Declaring Repositories（配国内镜像查这里）：https://docs.gradle.org/current/userguide/declaring_repositories.html
- Kotlin DSL 参考（写脚本时查）：https://docs.gradle.org/current/userguide/kotlin_dsl.html
- Spring Initializr（生成 Gradle 项目选 Kotlin DSL）：https://start.spring.io/

访问日期：2026-12-12
