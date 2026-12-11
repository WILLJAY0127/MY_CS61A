---
title: Spring 学习路线与甄选（像 Docker 那样每天一站）
tags:
  - 类型/方法
  - 领域/Java
  - 领域/学习方法
  - 场景/个人项目
  - 状态/进行中
created: 2026-12-11
updated: 2026-12-11
status: 进行中
---

# Spring 学习路线与甄选

> **一句话结论**：Spring **没有** Docker 那种「一条免费路径包打天下」的东西。官方只有三块：Guides（约百篇、每篇 15~30 分钟、免费）、Reference（手册、免费、唯一权威）、Academy（有 Learning Paths，但只有一条且指向证书，Pro 收费）。所以「像 Docker 那样」只能**用 Guides 当每天一站，用 Reference 补机制**。当前主线是 Spring Boot 4.x，基线 Java 17，网上大量 2.x/3.x 教程直接不能用。

## 一、先认门（2026-12-11 逐页验证）

| 官方入口 | 是什么 | 免费 | 它在 Docker 那边对应什么 |
| --- | --- | --- | --- |
| [Guides](https://spring.io/guides) | 约百篇单点教程，每篇 15~30 分钟，自带完整代码 | 是 | **这就是「每天一站」的素材库**，对应 Docker 的 learn/content |
| [Reference](https://docs.spring.io/spring-boot/) | 官方手册，讲清「为什么这样设计」 | 是 | 对应 Docker 的 Manuals |
| [Spring Academy](https://spring.academy/) | 项目式课程 + 浏览器实验环境 | 基础免费，Pro 收费 | 对应 Docker 的 learning paths，但**只有一条路径** |
| [Quickstart](https://spring.io/quickstart) | 5 分钟生成并跑起一个应用 | 是 | 对应 Docker 的 Get started |

**Academy 那条唯一的官方路径**（[spring.academy/paths](https://spring.academy/paths)）是给证书考试准备的，4 门课合计约 26 小时：

| 课程 | 课节 | 时长 |
| --- | --- | --- |
| Introduction to the Spring Professional Learning Path | 4 | 34m |
| Building a REST API with Spring Boot | 20 | 5h 10m |
| Spring Framework Essentials | 48 | 8h 42m |
| Spring Boot | 45 | 11h 37m |

它的问题是：**路径只有一条，且终点是考证**。你要的是「明白怎么一回事」，不是拿证，所以下面不用它当主线，只在「想有人带着做」时选修 `Building a REST API with Spring Boot` 这一门。

## 二、版本：先对齐，再动手

| 项 | 当前要求（官方系统要求页） | 对你的影响 |
| --- | --- | --- |
| Spring Boot | 4.x。文档站系统要求页当前写 **4.2.0**，项目页徽标是 **4.0.6** | 具体小版本以 [start.spring.io](https://start.spring.io/) 生成的为准，别手填 |
| Java | **至少 17**，兼容到 27 | 你 starter-kit 用的 `temurin:17` 正好达标 |
| Spring Framework | **7.x**（4.2 要求 7.1+） | 网上讲 5.x 的 IoC 文章结构已变 |
| Maven | **3.6.3+** | 你的 `maven:3.9` 达标 |
| 内嵌容器 | Tomcat 11（Servlet 6.1）/ Jetty 12.1 | `javax.servlet.*` 全部改成 `jakarta.servlet.*` |
| 原生镜像 | GraalVM **25+** | 阶段 C 再碰 |

**最致命的一条**：网上 2020~2023 年的 Spring 教程，八成是 2.x/3.x，`javax.*` 包名、配置属性、Security 配置写法都可能对不上。看到 `javax.servlet` 或 `WebSecurityConfigurerAdapter` 就直接关掉。

## 三、这条路线的终点（先定验收，再排内容）

「明白怎么一回事」不是感觉，是能回答这 5 个问题。答不上来，读再多 guides 也只是会抄。

| # | 问题 | 怎么自证（都有可执行的办法） |
| --- | --- | --- |
| 1 | Bean 是谁创建的？什么时候创建、什么时候销毁？ | 注入 `ApplicationContext`，打印 `getBeanDefinitionNames()`；给 Bean 加 `@PostConstruct` / `@PreDestroy` 打日志 |
| 2 | 自动配置凭什么生效？ | 启动加 `--debug`，看 `CONDITIONS EVALUATION REPORT`；或加 actuator 后访问 `/actuator/conditions` |
| 3 | 配置从哪来？谁覆盖谁？ | 同一个 key 分别写在 `application.yml`、环境变量、`--key=value` 里，看谁赢 |
| 4 | 一个请求进来，依次经过哪些层？ | 自己加一个 `Filter` 和一个 `HandlerInterceptor`，各打一行日志，看顺序 |
| 5 | 事务边界在哪？为什么自调用会失效？ | 写 A 方法调本类 B 方法（B 上有 `@Transactional`），复现失效，再用注入自身/拆类修好 |

## 四、五站主线（12 篇 Guides + 5 节 Reference）

按站排，每站都有官方原文和产出。**不发明练习**，练习就是你自己的项目。

### 第 1 站：跑起来（约 1 小时）

| 内容 | 入口 | 时间 |
| --- | --- | --- |
| Quickstart | https://spring.io/quickstart | 10min |
| Building an Application with Spring Boot | https://spring.io/guides/gs/spring-boot | 15min |
| Building a RESTful Web Service | https://spring.io/guides/gs/rest-service | 30min |

**产出**：一个 `GET /greeting?name=x` 返回 JSON 的应用，能 `mvn spring-boot:run` 起来。

### 第 2 站：搞懂容器（核心站，约 3 小时）

这一站不在 Guides 里，在 **Spring Framework Reference** 的 IoC 章节。它是「明白怎么一回事」的地基，别跳。

| 内容 | 入口 |
| --- | --- |
| Introduction to IoC and Beans | https://docs.spring.io/spring-framework/reference/core/beans/introduction.html |
| Container Overview（容器启动做了什么） | https://docs.spring.io/spring-framework/reference/core/beans/basics.html |
| Bean Overview（定义、命名、实例化） | https://docs.spring.io/spring-framework/reference/core/beans/definition.html |
| Bean Scopes（singleton / prototype / request） | https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html |
| Using `@Autowired`（含 `@Primary`、`@Qualifier`） | https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired.html |

读法：**只看每节开头的图和第一段，然后去改自己的代码验证**。Reference 是手册，不是读物，逐字读会耗掉一周。

**产出**：一页纸画出「BeanDefinition 注册 → 实例化 → 依赖注入 → 初始化 → 使用 → 销毁」，并标注哪一步是 `BeanPostProcessor` 介入的。

### 第 3 站：数据与事务（约 1.5 小时）

| 内容 | 入口 | 时间 |
| --- | --- | --- |
| Accessing Relational Data using JDBC | https://spring.io/guides/gs/relational-data-access | 30min |
| Accessing Data with JPA | https://spring.io/guides/gs/accessing-data-jpa | 30min |
| Managing Transactions | https://spring.io/guides/gs/managing-transactions | 30min |

**产出**：把第 1 站的接口改成从 PG 读数据，并复现一次「自调用事务失效」。

### 第 4 站：Web 横切与测试（约 1.5 小时）

| 内容 | 入口 | 时间 |
| --- | --- | --- |
| Building a RESTful Web Service with Actuator | https://spring.io/guides/gs/actuator-service | 30min |
| Testing the Web Layer | https://spring.io/guides/gs/testing-web | 30min |
| Uploading Files | https://spring.io/guides/gs/uploading-files | 30min |

**产出**：`/actuator/health` 返回 `UP`，`/actuator/conditions` 能看到自动配置的判定明细。

> 参数校验（`@Valid`）官方有对应 guide，但标题会变，去 https://spring.io/guides 搜 `Validating` 自己拿最新链接，别记 slug。

### 第 5 站：打包上线（约 1 小时）

| 内容 | 入口 | 时间 |
| --- | --- | --- |
| Spring Boot with Docker | https://spring.io/guides/gs/spring-boot-docker | 30min |
| 外部化配置（手册章节） | 从 https://docs.spring.io/spring-boot/ 进 Reference，搜 `Externalized Configuration` | 30min |

**产出**：接回你的 `部署/starter-kit`，用 `backend.Dockerfile` 打出镜像并通过 `/actuator/health`。

## 五、甄选：必做 / 按条件 / 别碰

### 必做

上面 12 篇 Guides + 5 节 Reference，合计约 8 小时。**这是「明白怎么一回事」的下限，不能再少**。

### 按条件（有需求再看，每篇 30 分钟）

| 内容 | 什么条件下看 |
| --- | --- |
| [Securing a Web Application](https://spring.io/guides/gs/securing-web) | 要做登录，先用最简的 `formLogin` 跑通 |
| [Scheduling Tasks](https://spring.io/guides/gs/scheduling-tasks) | 要做定时任务（对照 Linux 的 cron） |
| [Consuming a RESTful Web Service](https://spring.io/guides/gs/consuming-rest) | 要调千帆/Dify 之类的 HTTP 接口 |
| [Accessing JPA Data with REST](https://spring.io/guides/gs/accessing-data-rest) | 想 5 分钟搓个内部管理接口 |
| [Centralized Configuration](https://spring.io/guides/gs/centralized-configuration) | 有多环境 + 多实例才需要（那是 Spring Cloud Config） |
| [Vault Configuration](https://spring.io/guides/gs/vault-config) | 有密钥管理要求时 |

### 别碰（附「什么时候再回来」）

| 内容 | 为什么现在别碰 | 什么时候回来 |
| --- | --- | --- |
| Spring Cloud 全家桶（Config / Gateway / OpenFeign / LoadBalancer / CircuitBreaker） | 单机单体阶段一个都用不上，学了也没地方验证 | 真拆出第二个服务时，对应部署阶段 D |
| Spring Security 深水区（OAuth2 Authorization Server、SAML、复杂方法级表达式） | 概念量比 Spring 本体还大，会把你拖离主线 | 要做第三方登录/开放平台时 |
| WebFlux / Reactor 响应式 | MVC 够用；响应式会改变你写代码的整个习惯 | 明确遇到阻塞瓶颈，且压测证明是线程模型问题 |
| Spring Batch / Integration / Cloud Stream / StateMachine / Modulith / Spring AI | 按场景存在，不属于「打地基」 | 有对应业务需求时单独开坑 |
| GraalVM Native Image | 构建慢、反射受限，你现在最不需要的就是多一个变量 | 阶段 C 做启动优化时 |
| XML 配置、`javax.*`、Spring Boot 2.x/3.x 教程 | 与 4.x 不兼容，学了要重学 | 永远不用 |
| Spring Certified Professional 证书课 | 为考证设计，不解决「明白怎么一回事」 | 明确要证书或要跳槽时 |

**判断法**：一个 Spring 模块值不值得现在学，只问一句——**我今天这个项目里，有没有一个能跑起来验证它的地方？** 没有，就归到「别碰」。

## 六、排期（别一次开四条线）

你手上已经有部署 A~D、Linux 运维、架构书三条线。Spring 这条**只做第 1、2 站**，约 4 小时，一周内完成；第 3~5 站等项目真需要时按站补。

| 方案 | 内容 | 适合 |
| --- | --- | --- |
| **推荐：最小版** | 第 1 站 + 第 2 站，约 4 小时 | 现在。先把「Bean 怎么来的」搞明白 |
| 完整版 | 五站全做，约 8 小时，分 2~3 周 | 等部署阶段 A 跑通、有余力时 |
| 课程版 | Academy 的 `Building a REST API with Spring Boot`（5h10m） | 想有人带着做、且不介意注册账号 |

**和项目合流**：第 1 站的产出直接就是你后端项目的一个接口；第 3 站就是把接口接上 PG；第 5 站就是接回 starter-kit。**没有一个练习是凭空造的**。

## 七、验收标准

- [ ] 能不看文档，用 `start.spring.io` 生成项目并跑起来
- [ ] 能说出 `@Component` / `@Service` / `@Repository` / `@Bean` 的区别，以及为什么前三个本质一样
- [ ] 能解释 `@SpringBootApplication` 展开后是哪三个注解
- [ ] 用 `--debug` 找到至少一条自动配置**没生效**的原因（`@ConditionalOnMissingBean` / `@ConditionalOnClass`）
- [ ] 能画出请求经过的 Filter → Interceptor → Controller 顺序，并有日志为证
- [ ] 能复现并修复一次 `@Transactional` 自调用失效
- [ ] `/actuator/health` 在容器里返回 `UP`，且被 compose 的 healthcheck 消费

## 八、参考

- Spring Guides（每天一站的素材库）：https://spring.io/guides
- Spring Boot 项目页（版本徽标）：https://spring.io/projects/spring-boot
- Spring Boot 系统要求（Java 17+、Framework 7.x、Maven 3.6.3+）：https://docs.spring.io/spring-boot/system-requirements.html
- Spring Boot Reference：https://docs.spring.io/spring-boot/
- Spring Framework Reference · IoC Container：https://docs.spring.io/spring-framework/reference/core/beans.html
- Spring Academy 学习路径（含 4 门课清单与时长）：https://spring.academy/paths
- Spring Initializr：https://start.spring.io/

访问日期：2026-12-11
