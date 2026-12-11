---
title: Java 在容器里做热重载：三种模式与真实边界
tags:
  - 类型/笔记
  - 领域/Java
  - 领域/部署
  - 场景/个人项目
  - 状态/已完成
created: 2026-12-10
updated: 2026-12-10
status: 已完成
---

# Java 在容器里做热重载

> **一句话结论**：Java 不是脚本语言，JVM 启动后就把 class 读进内存了，改文件本身没有任何作用。所谓「容器里改代码生效」，本质只有两条路：**先编译再让工具重启上下文**（Spring Boot DevTools），或者**用字节码增强工具做真正的热替换**（JRebel / HotswapAgent）。而日常开发最省事的其实是第三条：**应用根本不放容器，容器只跑数据库和 Redis**。

## 一、先分清三种模式

很多人把「bind mount + 容器」当成一种东西，其实是三种完全不同的用法，改代码后的行为差别很大：

| 模式 | 应用跑在哪 | 改完代码发生什么 | 适用 |
| --- | --- | --- | --- |
| A. 容器只跑中间件 | 宿主机 IDEA | IDE 自己重启，1 秒级 | **日常开发，推荐默认** |
| B. DevTools + bind mount | 容器内 JDK | 本地编译 → class 落进挂载目录 → 上下文重启 | 要验证容器环境、依赖 Linux 系统库 |
| C. jar 打进镜像 | 容器内 JRE | 什么都不发生，必须重建镜像 | 生产、联调、演示 |

B 模式就是「Java 版热重载」的全部真相。它**不是**「改源码立刻生效」，中间隔着一次编译。

## 二、为什么 Java 做不到 Node/Python 那样

| | 脚本语言 | Java |
| --- | --- | --- |
| 运行方式 | 每次执行都重新解析源码 | JVM 启动时把 `.class` 解析成内部结构 |
| 改源码 | 下次执行自然生效 | 文件变了，JVM 不会回头再读 |
| 即便挂了源码 | 有意义 | 没意义，容器里看到 `.java` 也不会编译 |

JVM 自带的 HotSwap（JDI/JPDA，IDEA 的「Update classes and resources」用的就是它）限制很硬：**只能替换方法体**，不能新增方法、字段、类，不能改签名，也就不能重载 Spring 上下文。所以生态里长出了两类补丁：

- **快速重启**：Spring Boot DevTools，丢掉 Spring 上下文重建，JVM 不重启。改 Controller 里一行代码够用。
- **字节码热替换**：JRebel（商业）、HotswapAgent + DCEVM（开源），能改结构，但配置复杂、对框架支持有坑。

## 三、模式 B 的最小可运行示例

### 3.1 pom 加 DevTools

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>
    <optional>true</optional>
</dependency>
```

### 3.2 IDE 打开自动编译

IDEA：`Settings → Build, Execution, Deployment → Compiler` 勾选 `Build project automatically`；再到 `Advanced Settings` 勾选 `Allow auto-make to start even if developed application is currently running`。

不开这个，你改完源码 `target/classes` 里还是旧 class，容器里当然没反应——这是最常见的「假故障」。

### 3.3 开发用 Dockerfile（只装 JDK，不打包应用）

```dockerfile
FROM eclipse-temurin:17-jdk
WORKDIR /app
# class 和依赖都从宿主机挂进来，镜像里什么都不放
CMD ["java", "-cp", "classes:lib/*", "com.demo.DemoApplication"]
```

```bash
docker build -t spring-dev .
```

### 3.4 本地先编译，再挂两个目录

```bash
# 1) 编译出 class，同时把依赖拷到一个固定目录
mvn -q clean compile dependency:copy-dependencies -DoutputDirectory=target/lib

# 2) 确保两个目录先存在（见第四节权限坑）
mkdir -p target/classes target/lib

# 3) 挂载运行
docker run -d --name spring-demo -p 8080:8080 \
  -v "$(pwd)/target/classes:/app/classes" \
  -v "$(pwd)/target/lib:/app/lib" \
  spring-dev
```

注意 `-cp "classes:lib/*"` 有两段：**只挂 `classes` 是不够的**，Spring 的依赖 jar 不在里面，会直接 `NoClassDefFoundError`。`lib/*` 由 JVM 自己展开成目录下所有 jar。

### 3.5 闭环

```
IDEA 改 .java
  → IDE 自动编译，写 target/classes，mtime 变化
  → bind mount 让容器内 /app/classes 立刻看到新 class
  → DevTools 监听到 classpath 目录变化
  → 丢掉 Spring 上下文重建（JVM 不退出）
  → 浏览器刷新看到新效果
```

改完代码到页面生效，通常 1~3 秒。

## 四、六个坑（按踩到的概率排序）

**1. 只挂源码，不编译**
最典型。挂 `src/` 进容器毫无意义，不需要编译器的容器不会帮你编译。必须挂 `target/classes`，且 IDE 真的编译过。

**2. 只挂 classes，不挂依赖**
`-cp "classes:classes/*"` 这种写法看着对，其实 `classes/*` 只匹配目录下第一层（`com/`），不是 jar，等于没加。缺依赖就 `NoClassDefFoundError`。

**3. Docker Desktop 上文件事件不穿透**
Windows/macOS 的 bind mount 要穿过一层 VM 和文件共享，inotify 事件可能延迟甚至丢失，表现是「改完代码容器半天不动」。在 WSL2 下尤其明显：**项目放 `/mnt/d/...` 比放 `/home/...` 慢 5~10 倍，且事件更不可靠**。这一条和 [阶段A-本机跑通](../../部署/阶段A-本机跑通.md) 里「项目必须放 WSL 文件系统」是同一个根因。

**4. 目录属主是 root，IDE 写不进去**
Linux 上 bind mount 目标目录不存在时，Docker 会替你以 root 建一个。之后 IDE 以普通用户编译，`Permission denied`。先 `mkdir -p` 再挂，或加 `--user "$(id -u):$(id -g)"`。

**5. DevTools 是「快速重启」，不是「热替换」**
上下文会重建，所以 `@PostConstruct`、`ApplicationRunner`、连接池、缓存预热**全部重跑**。静态字段、Bean 定义变更、方法签名变更可能失效，需要完整重启。别指望它像 JRebel。

**6. 别把这套带上生产**
`spring-boot-maven-plugin` 的 `repackage` 默认会把 devtools 排除出 fat jar，但如果你是手动 `-cp` 或自己拷依赖，就要自己保证别把 devtools 带进去。上线永远是「jar 打进镜像 + `java -jar`」。

### 改完没反应，按这四步查

```bash
# ① 宿主机上 class 真的更新了吗
ls -l --time-style=full-iso target/classes/com/demo/

# ② 容器里看得到吗
docker exec spring-demo ls -l /app/classes/com/demo/

# ③ 容器里的依赖在吗
docker exec spring-demo ls /app/lib | head

# ④ DevTools 有没有触发重启
docker logs --tail=50 spring-demo
```

哪一步断了，问题就在哪一段，不用瞎猜。

## 五、模式 A：为什么更推荐日常用它

```
docker compose up -d postgres redis     # 中间件进容器
# IDEA 直接 Run DemoApplication，连 localhost:5432 / localhost:6379
```

优点很直接：

- 没有文件事件同步问题，IDE 自己管编译
- 断点调试、内存分析、JProfiler 全都正常
- 改配置、改依赖不用重建镜像
- 启动最快的那个

代价是「本机和容器环境不一致」。但你的系统在阶段 A 已经用 compose 起过全栈了，**一致性由阶段 A 的一次跑通兜底，日常开发没必要每次都背这个成本**。

判断标准：**要验证的是「业务代码」就用 A；要验证的是「容器环境」（系统库、时区、文件权限、JDK 版本）才用 B。** 上线用 C。

## 六、参考

- Spring Boot DevTools 官方文档（自动重启、LiveReload、生产排除）：https://docs.spring.io/spring-boot/reference/using/devtools.html
- Spring Boot Maven Plugin repackage（devtools 排除规则）：https://docs.spring.io/spring-boot/maven-plugin/repackage.html
- Docker bind mounts：https://docs.docker.com/engine/storage/bind-mounts/
- Docker Desktop WSL2 最佳实践（项目放哪、性能差异）：https://docs.docker.com/desktop/features/wsl/best-practices/
- HotswapAgent（开源字节码热替换）：https://github.com/HotswapProjects/HotswapAgent
- JRebel（商业热替换，了解边界即可）：https://www.jrebel.com/

访问日期：2026-12-10
