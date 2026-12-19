---
title: Maven 学习路线与甄选（从官方开始，用你自己的项目当练习）
tags:
  - 类型/方法
  - 领域/Java
  - 领域/学习方法
  - 场景/个人项目
  - 状态/进行中
created: 2026-12-19
updated: 2026-12-19
status: 进行中
---

# Maven 学习路线与甄选

> **一句话结论**：Maven 的兼容性对你**比 Gradle 省心**——最新稳定版 **3.10.2 只需 JDK 8 就能跑**，你现在的 JDK 1.8 直接能用；Maven 4 还在 RC 且要 JDK 17，先别碰。官方入口全在 `maven.apache.org/guides/` 的 User Centre。而且你**已经有两个真实多模块 Maven 项目**（ai-lab、ms-lab），所以这次不用造练习——直接拿 `AI/副线与参考/ai-lab/pom.xml` 当标本，约 3 小时搞懂「一个 Spring Boot 多模块项目是怎么被构建出来的」。

## 一、先认门（2026-12-19 逐页验证）

官方只有一个入口：[Maven Documentation](https://maven.apache.org/guides/)（User Centre），页面底部标注 Last Published 2026-12-14。结构如下——**只走前两块**，其余按条件或跳过。

| 官方板块 | 内容 | 你走不走 |
| --- | --- | --- |
| **Maven Build Fundamentals** | Getting Started in 5 Minutes、Getting Started in 30 Minutes | **全走（第 1 站）** |
| **Getting Started with Maven** | Build Lifecycle、POM、Profiles、Configuring Plug-ins、POM Overview、Settings Overview | **全走（第 2 站）**——Maven 的心智地基 |
| **Maven Build Config Fundamentals** | Standard Directory Layout、Repositories、Dependency Mechanism、Optional & Exclusions | **走前 4 个**（第 2 站）；Archetype 相关按条件 |
| **Maven Repository Centre** | Mirror Settings、Using Proxies、Central Repository | **只走 Mirror Settings**（国内必配），其余按条件 |
| **Guides**（散篇） | Multiple Modules、Toolchains、Targeting Java Version、Profiles 等 | **按条件**，第 3 站挑 4 篇 |
| **Plugin Developer Centre** | 开发自定义插件 | **现在别碰** |
| **Site** 子板块 | 生成项目站点文档 | **别碰**（现代项目不用这套） |
| **Maven Developer Centre** | 开发 Maven 本身 | **别碰** |

> 注意：网上流传很广的《Maven by Example》是 **Sonatype 出的书，不是 Apache 官方**。写得不错，但官方路线优先；它放在「按条件」里，想系统补时再看。

## 二、版本与 JDK：对齐（这次没有决策焦虑）

和 Gradle 那条路线不同，Maven 对你的 JDK 1.8 **完全友好**，先确认两件事即可。

| 项 | 官方当前状态（[Download](https://maven.apache.org/download.cgi) + [What's new in Maven 4](https://maven.apache.org/whatsnewinmaven4.html)） | 对你的影响 |
| --- | --- | --- |
| 当前稳定版 | **Maven 3.10.2**（latest release）；3.9.16 仍在维护，建议升到 3.10.2 | 用这个 |
| 运行所需 JDK | **Maven 3.9+ 要求 JDK 8 及以上** | ✅ 你现在 JDK 1.8 直接达标，不用升 |
| Maven 4.0 | 仍是 **RC**（最新 rc-7，2026-09-24），not suitable for production；运行需 **JDK 17** | ❌ 现在不上，等 GA + 团队需要时再说 |
| 编译目标 JDK | 可用 [Toolchains](https://maven.apache.org/guides/mini/guide-using-toolchains.html) 或 `maven.compiler.source/target` 指定，与运行 Maven 的 JDK 解耦 | ai-lab 里的 `<java.version>17</java.version>` 就是这个机制 |

**结论**：装 **Maven 3.10.x**，跑在你现有的 JDK 8 上。等真要上 Maven 4 时再升 JDK 17，现在不提前背债。

### 顺手做：用 Maven Wrapper，少装一个本机 Maven

和 Gradle Wrapper 同一个思路——官方有 [Apache Maven Wrapper](https://maven.apache.org/wrapper/)：

- 在已有 Maven 的环境里跑一次 `mvn wrapper:wrapper`，会生成 `mvnw` / `mvnw.cmd` / `.mvn/wrapper/`，提交进仓库。
- 之后任何人（包括 CI、三个月后的你）都用 `./mvnw <goal>`，**版本被锁死**，不依赖谁本机装没装 Maven、装的哪个版本。
- 你现有项目（ai-lab、ms-lab）**还没有 Wrapper**，这是这次学习的一个产出物——给其中一个加上。

### 顺手做：配国内镜像（不做会卡到怀疑人生）

Maven 首次构建要从 Maven Central 下载依赖，国内很慢。在 `~/.m2/settings.xml`（没有就新建）里配阿里云镜像：

- 官方说明：[Mirror Settings](https://maven.apache.org/guides/mini/guide-mirror-settings.html) + [Settings Overview](https://maven.apache.org/settings.html)
- 镜像地址用阿里云：`https://maven.aliyun.com/repository/public`，`<mirrorOf>*</mirrorOf>`
- 这是国内用户的**必做环境项**，配完首次构建从几十分钟降到几分钟。

## 三、这条路线的终点（先定验收，再排内容）

学 Maven 不是为了「会抄 pom.xml」，是能回答这 5 个问题。答不上来，看再多也是会复制粘贴。**每一题都拿你 ai-lab 的真实 pom 验证。**

| # | 问题 | 怎么自证（用 ai-lab 当标本） |
| --- | --- | --- |
| 1 | `mvn package`、`mvn install`、`mvn deploy` 差在哪？构建产物分别去哪了？ | 在 ai-lab 跑一遍，看 `target/` 生成 jar、`~/.m2/repository/com/ailab/` 下出现 SNAPSHOT；说清 default 生命周期的 phase 顺序 |
| 2 | ai-lab 根 pom 里的 `<parent>` 继承了什么？没写的插件版本是谁定的？ | 跑 `mvn help:effective-pom`，对比原始 pom，看 `spring-boot-starter-parent` 注入了哪些插件版本和属性 |
| 3 | 依赖的 `scope`（compile / provided / runtime / test）有什么用？传递依赖冲突时谁赢？ | 跑 `mvn dependency:tree`，找一个 `test` scope 依赖；人为制造一个版本冲突，看「最近优先」调解结果，再用 `<exclusion>` 排除 |
| 4 | ai-lab 用 `<java.version>17</java.version>` 是怎么生效的？怎么改成别的编译目标？ | 查 [Targeting a Java Version](https://maven.apache.org/guides/mini/guide-java-target.html)；知道它最终喂给了 `maven-compiler-plugin` 的 source/target |
| 5 | 构建失败 / 依赖拉不下来，怎么定位？ | 会用 `-X`（debug）、`-e`（stacktrace）、`mvn dependency:tree -Dverbose`、看 `~/.m2/repository` 里是否有 `.lastUpdated` 失败缓存 |

## 四、主线站点（3 站，约 3 小时）

### 第 1 站：跑通第一次（约 40 分钟，必做）

| 内容 | 官方链接 | 产出 |
| --- | --- | --- |
| Maven in 5 Minutes | https://maven.apache.org/guides/getting-started/maven-in-five-minutes.html | 用 `mvn archetype:generate` 生成一个最简项目，`mvn package` 出 jar |
| Getting Started in 30 Minutes | https://maven.apache.org/guides/getting-started/index.html | 深度入门：依赖、构建、POM 基本结构 |

> 这一站可以**快速过**——你已经有 ai-lab，5 分钟教程的目的只是让你亲手敲一遍 `mvn` 命令、看到 `BUILD SUCCESSFUL`，建立手感。重点在第 2 站。

### 第 2 站：构建核心模型（约 1.5 小时，必做，Maven 的心智地基）

这一站不在「教程」里，在 User Centre 的「Getting Started with Maven」和「Build Config Fundamentals」。**它是搞懂「pom.xml 每一行在干嘛」的关键**，别跳。

| 内容 | 官方链接 | 为什么必读 |
| --- | --- | --- |
| The Build Lifecycle | https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html | Maven 一切的骨架：三套生命周期、phase 顺序、goal 绑定 |
| The POM | https://maven.apache.org/guides/introduction/introduction-to-the-pom.html | POM 是什么、坐标 GAV、parent 继承 |
| POM Overview（参考手册） | https://maven.apache.org/pom.html | 全量字段参考，**只查不读**；写脚本时翻 |
| The Dependency Mechanism | https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html | 传递依赖、依赖调解（最近优先）、scope、`<dependencyManagement>` |
| Standard Directory Layout | https://maven.apache.org/guides/introduction/introduction-to-the-standard-directory-layout.html | 约定优于配置：`src/main/java` 为什么放在那 |
| Repositories | https://maven.apache.org/guides/introduction/introduction-to-repositories.html | 本地仓库 / 远程仓库 / 快照的概念 |
| Configuring Plug-ins | https://maven.apache.org/guides/mini/guide-configuring-plugins.html | 插件怎么配；Spring Boot 本质就是一套插件 |
| Settings Overview + Mirror Settings | https://maven.apache.org/settings.html + https://maven.apache.org/guides/mini/guide-mirror-settings.html | `settings.xml` 结构、配国内镜像（环境必做） |

**产出**：打开 `AI/副线与参考/ai-lab/pom.xml`，能逐项解释——`<parent>` 继承了谁、`<packaging>pom</packaging>` 为什么不是 jar、`<modules>` 怎么聚合子模块、`<java.version>` 怎么传到编译插件。

### 第 3 站：实战补的 4 篇（约 1 小时，必读，用你自己的项目验证）

| 内容 | 官方链接 | 为什么现在就要 |
| --- | --- | --- |
| Using Multiple Modules in a Build | https://maven.apache.org/guides/mini/guide-multiple-modules.html | ai-lab 和 ms-lab 都是多模块，`<modules>` + 父子 pom 怎么协作，读懂它 |
| Targeting a Java Version | https://maven.apache.org/guides/mini/guide-java-target.html | ai-lab 的 `<java.version>17</java.version>` 就在这里；以后切编译目标靠它 |
| Using Toolchains | https://maven.apache.org/guides/mini/guide-using-toolchains.html | 想在 JDK 8 上跑 Maven、却编译 Java 17 时用（和 Gradle toolchain 同一思路） |
| Introduction to Profiles | https://maven.apache.org/guides/introduction/introduction-to-profiles.html | dev/prod 多环境配置切换（对应你部署计划的多环境） |

> 读法：**每篇只看「为什么 + Example」段，然后去 ai-lab 里找对应元素验证**。Maven 文档偏老、偏啰嗦，逐字读会耗掉一周。

## 五、甄选：必做 / 按条件 / 别碰

### 必做（下限，不能再少）

第 1 站 2 篇 + 第 2 站 8 篇 + 第 3 站 4 篇，合计约 3 小时。外加两个**环境必做项**：

- 给 ai-lab（或 ms-lab）加 **Maven Wrapper**（`mvnw`），提交进仓库
- 在 `~/.m2/settings.xml` 配好**阿里云镜像**，首次构建不卡

### 按条件（有需求再看，每篇 15~30 分钟）

| 内容 | 官方链接 | 什么条件下看 |
| --- | --- | --- |
| Optional Dependencies and Dependency Exclusions | https://maven.apache.org/guides/introduction/introduction-to-optional-and-excludes-dependencies.html | 遇到传递依赖冲突、要排除某个 jar 时 |
| Spring Boot Maven Plugin 参考 | 从 https://docs.spring.io/spring-boot/ 进 Reference 搜「Maven Plugin」 | 打可执行 jar、分层 jar、原生镜像时 |
| Using Multiple Repositories | https://maven.apache.org/guides/mini/guide-multiple-repositories.html | 项目要配多个仓库（如公司私服 + 公共仓库）时 |
| Repository / 私服发布（Nexus 等） | https://maven.apache.org/repository-management.html | 要把内部库发布到私服、或配 `<distributionManagement>` 时 |
| Configuring for Reproducible Builds | https://maven.apache.org/guides/mini/guide-reproducible-builds.html | 要做 CI 可复现构建时 |
| Sonatype《Maven by Example》书 | 非官方，搜书名 | 想系统补一遍、且不介意读第三方资料时 |
| What is an Archetype / Creating Archetypes | https://maven.apache.org/guides/introduction/introduction-to-archetypes.html | 要做项目脚手架模板时（平时用 start.spring.io 就够） |

### 别碰（附「什么时候再回来」）

| 内容 | 为什么现在别碰 | 什么时候回来 |
| --- | --- | --- |
| Plugin Developer Centre（写自定义插件） | 你现在是「用插件」，不是「做插件」；学了没地方验证 | 团队需要内部定制构建插件时 |
| Maven 4.0 的新特性（构建缓存、新模型等） | 4.0 还是 RC，不稳定，且要 JDK 17；现在学了用不上 | 4.0 GA + 团队决定升级时 |
| Site 子板块（生成项目站点 / apt 格式 / snippet macro） | 现代项目用 Swagger/OpenAPI、外部文档站，Maven Site 基本废弃 | 维护一个老项目、它还在用 site 时 |
| Using Ant with Maven（guide-using-ant） | Ant 已被 Maven/Gradle 取代，混合构建是历史包袱 | 接手一个还在用 Ant 的老古董时 |
| Maven 1.x / 2.x 的教程和博客 | 语法、插件、生命周期都已变；看到 `maven-compiler-plugin` 用很老配置的直接关 | 永远不看 |
| Modello、Extensions、Classloading 等冷门 | 日常构建用不到，属于 Maven 内核 / 高级定制 | 排查极端构建问题、或写 Maven 插件时 |

**判断法**：一个 Maven 主题值不值得现在学，只问一句——**ai-lab 或 ms-lab 里，有没有一个能跑起来验证它的地方？** 没有，就归到「别碰」。

## 六、排期（别一次开四条线）

你手上已经有：部署 A~D、Linux 运维、Spring、Gradle、架构书、JVM 书。Maven 这条**只做 3 站**，约 3 小时，一个周末搞定。

| 方案 | 内容 | 适合 |
| --- | --- | --- |
| **推荐：最小版** | 第 1 站 + 第 2 站，约 2 小时，一晚 + 一上午 | 现在。先把「Maven 怎么把 ai-lab 构建出来」搞懂 |
| 完整版 | 加第 3 站 4 篇 + 给项目加 Wrapper/镜像，约 3 小时 | 开始改 ai-lab / ms-lab 之前 |
| 迁移版 | 把某个模块和 Gradle 那篇对照，理解两种工具的同与异 | 学完 Gradle 后做，加深两边理解（见第八节） |

**和项目合流**：练习就是你自己的 ai-lab——第 2 站读它的根 pom，第 3 站读它的多模块结构和 `java.version`。**没有一个练习是凭空造的**，读完你对自己项目的构建就从「能跑」变成「懂了」。

## 七、验收标准

- [ ] 能读懂 `AI/副线与参考/ai-lab/pom.xml`：解释 `<parent>` 继承、`<packaging>pom</packaging>`、`<modules>` 聚合、`<java.version>` 的作用
- [ ] 能说出 default 生命周期的关键 phase 顺序，并解释 `mvn package` / `install` / `deploy` 产物分别去了哪（target / 本地仓库 / 远程仓库）
- [ ] 能说清 compile / provided / runtime / test 四种 scope 的区别，并在 ai-lab 里找出一个 `test` scope 依赖
- [ ] 会用 `mvn dependency:tree` 找到一个传递依赖，并能用 `<exclusion>` 排除它
- [ ] 会用 `mvn help:effective-pom` 看出「继承 spring-boot-starter-parent 后真正生效的 POM」，说出 parent 注入了什么
- [ ] 配好阿里云镜像，ai-lab 首次构建不卡（记录首次构建耗时）；并给项目加好 Maven Wrapper（`mvnw`）
- [ ] 知道 Maven 3.10.x 跑在 JDK 8、Maven 4 还在 RC 不上；能用 `maven.compiler` 或 toolchains 指定编译目标版本
- [ ] 能说出 Maven 和 Gradle 的一条核心差异（见下节），并判断「你的项目为什么现在用 Maven 就够」

## 八、与其他计划的关系（含 Maven vs Gradle 对照）

你刚写完 [Gradle 学习路线甄选](Gradle学习路线甄选.md)，这两篇要连起来看——**不是二选一，是你两个都得懂**：ai-lab/ms-lab 是 Maven，新项目可能用 Gradle，维护和新建都要会。

| 维度 | Maven | Gradle |
| --- | --- | --- |
| 生命周期 | 三套固定生命周期（clean / default / site），phase 顺序固定 | 灵活 task 图，自己声明 task 间依赖 |
| 脚本 | XML 声明式（POM），约定强、灵活度低 | Kotlin / Groovy DSL，可编程、灵活 |
| 性能 | 默认无增量构建，靠插件自己实现 | 原生增量构建 + build cache，大项目快很多 |
| 多模块 | `<modules>` + parent POM 继承 | `settings.gradle` 的 `include` + convention plugin |
| 概念量 | 少，规范统一，全行业老项目多 | 多，灵活但容易写乱 |
| 运行 JDK | 3.10.x 需 JDK 8（你现在就够） | 9.x 需 JDK 17（你得先升） |
| 你现在的项目 | ai-lab / ms-lab（Spring Boot 3.2，已有） | 暂无 |

**对你的判断**：
- **维护现有项目**（ai-lab / ms-lab）→ 用 Maven，这篇路线就是为此。
- **新开 Spring Boot 项目** → 按 Spring 路线，start.spring.io 里 **Maven 和 Gradle 都能生成**；小项目求稳用 Maven，想体验增量构建/灵活配用 Gradle。两个 Wrapper 都会，切换无成本。
- 核心概念（依赖 scope、传递依赖、仓库、生命周期/任务）两边**同源**，学会一边另一边迁移很快——这也是为什么两篇计划挨着写。

- **与部署计划**：部署阶段 A 的 `backend.Dockerfile` 多阶段构建，Maven 项目 build 阶段是 `./mvnw package`，产物 `target/*.jar`，接进 Dockerfile。和 Gradle 的 `build/libs/*.jar` 只是路径不同。
- **与 JVM 书**：Maven 本身是一个 Java 进程，`mvn` 启动时的 JVM 参数在 `~/.mavenrc` / `MAVEN_OPTS`；大型构建调内存时会碰到，顺手观察，不专门学。

## 九、参考（链接 + 访问日期）

- Maven Documentation（User Centre 总入口）：https://maven.apache.org/guides/
- Maven Users Centre：https://maven.apache.org/users/
- Maven in 5 Minutes：https://maven.apache.org/guides/getting-started/maven-in-five-minutes.html
- Getting Started in 30 Minutes：https://maven.apache.org/guides/getting-started/index.html
- The Build Lifecycle：https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html
- The POM / POM Overview：https://maven.apache.org/guides/introduction/introduction-to-the-pom.html 、 https://maven.apache.org/pom.html
- The Dependency Mechanism：https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html
- Configuring Plug-ins：https://maven.apache.org/guides/mini/guide-configuring-plugins.html
- Settings Overview / Mirror Settings：https://maven.apache.org/settings.html 、 https://maven.apache.org/guides/mini/guide-mirror-settings.html
- Using Multiple Modules：https://maven.apache.org/guides/mini/guide-multiple-modules.html
- Targeting a Java Version / Using Toolchains：https://maven.apache.org/guides/mini/guide-java-target.html 、 https://maven.apache.org/guides/mini/guide-using-toolchains.html
- Introduction to Profiles：https://maven.apache.org/guides/introduction/introduction-to-profiles.html
- Apache Maven Wrapper：https://maven.apache.org/wrapper/
- Maven 下载 + JDK 要求：https://maven.apache.org/download.cgi
- What's new in Maven 4（为何 4.0 需 JDK 17）：https://maven.apache.org/whatsnewinmaven4.html
- Spring Initializr（生成项目时可选 Maven / Gradle）：https://start.spring.io/

访问日期：2026-12-19
