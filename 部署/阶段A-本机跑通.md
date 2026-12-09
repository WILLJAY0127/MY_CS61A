# 阶段 A：本机全栈跑通

> 对应总计划：[部署能力提升计划](部署能力提升计划.md)
> 时间：第 1~2 周 ｜ 前置：阶段 0（一台能 ssh 的 Linux / WSL）
> 本阶段唯一目标：**在一台干净机器上，一条命令把前端 + 后端 + PG + Redis 全起起来，删掉容器重建后数据不丢。**

## 0. 先跟官方教程走一遍（1~2 天，再碰自己的项目）

> 本节的取舍依据见 [技术文档甄选准则](../杂的文/方法/技术文档甄选准则.md)：必读 / 按条件读 / 别读 三分类，以及四个判断问题。以后学 K8s、PG、Nginx 都用同一套方法。

这份文档原来写成「任务驱动」：直接告诉你做什么，默认你已经懂。你要的是「文档驱动」：先知道 Docker 官方是怎么教的，再回头做自己的项目。顺序反过来，路就顺了。

Docker 官方有一套 10 个 Part 的入门教程（workshop），用一个小 todo 应用讲完全部核心概念，顺序设计得很好：先跑容器 → 再讲数据怎么不丢 → 再讲多容器 → **最后才讲镜像怎么瘦身（多阶段构建是第 9 个 Part，不是第一步）**。

### 甄选结果：10 个 Part 只做 7 个

官方 workshop 一共 10 个 Part，但不是每个都值得现在花时间。下面这张表就是「甄选」——**必做 7 个，速览 1 个，跳过 2 个**，必读合计约 4 小时。

| Part | 讲什么 | 判定 | 理由 | 时间 |
| --- | --- | --- | --- | --- |
| Part 1 | Overview + 跑通 | 必做 | 建立 image / container 的直觉 | 20min |
| Part 2 | Containerize | 必做 | 写第一个 Dockerfile | 40min |
| Part 3 | Update app | 速览 | 只讲改代码后重建，自己推得出来 | 10min |
| Part 4 | Share app | **跳过** | 推到 Docker Hub，阶段 C 才用得上 | 0 |
| Part 5 | Persist DB | 必做 | volume 讲得最清楚的一篇 | 30min |
| Part 6 | Bind mounts | 必做 | 开发时热更新要用 | 25min |
| Part 7 | Multi-container | 必做 | 容器之间怎么互相访问 | 35min |
| Part 8 | Compose | 必做 | 阶段 A 的核心，一条命令起全栈 | 40min |
| Part 9 | Best practices | 必做 | 多阶段构建 + `.dockerignore` | 30min |
| Part 10 | What next | **跳过** | 导流页，没有实际内容 | 0 |

### 官方文档里现在明确别读的

这些不是不重要，是**现在读会浪费你半天且用不上**。等对应的阶段再回来：

| 内容 | 什么时候读 |
| --- | --- |
| Docker Engine 安装文档（除 Ubuntu 安装那页） | 装的时候照抄命令即可，原理不用读 |
| Swarm mode 整章 | 永远不用，已被 K8s 取代（阶段 D 学 K8s） |
| `docker buildx` 多平台构建 | 阶段 C（要构建 arm64 镜像时） |
| Compose 的 `profiles` / `extends` / `secrets` 高级用法 | 真的需要时再查 |
| Docker Desktop 各项设置 | 不用读，默认值够用 |
| `docker` CLI 全量参考 | 永远不用读，用 `docker <命令> --help` |

### 每站入口

- **概念**：https://docs.docker.com/get-started/docker-overview/
- **官方 workshop（Part 1~9）**：https://docs.docker.com/get-started/workshop/
  进入后看左侧导航的 Part 1 到 Part 9（Part 10 是导流页，跳过），按顺序做。它是一步一条命令带你敲，每步都解释为什么，这正是「抄命令」和「学会」的区别。

### 怎么读 Docker 官方文档（比读哪一篇更重要）

Docker 文档每页结构固定，按这个顺序看效率最高：

1. **页面开头一两句话**——这页解决什么问题，先判断要不要读
2. **Examples / Usage 代码块**——先看怎么用，不要从头逐字读
3. **Reference 参数表**——用到哪个查哪个，不要背
4. 只在卡住时回头读中间的解释段落

英文读着费劲时：先看代码块和标题，通常能猜出七八成；再不行用浏览器整页翻译，但**术语不要翻译**（image、container、volume、bind mount 保留英文，否则搜不到答案）。

### 中文补充（可选，冲突时以官方为准）

https://yeasy.gitbook.io/docker_practice —— 中文入门书，概念讲得顺，但版本偏旧（部分命令参数已变），只当辅助理解。

> 走完 Part 1~9（跳过 Part 4 和 Part 10）再回来做第 2 节。跳过这一步直接抄命令，结果就是「跑通了但不知道为什么」，换个项目又不会。

## 1. 环境：装 Docker（没装过就看这节）

Windows 上两条路，选一条，都是官方文档：

| 方式 | 适合 | 入口 |
| --- | --- | --- |
| WSL2 + Docker Engine（推荐） | 想贴近生产的 Linux 环境 | https://docs.docker.com/engine/install/ubuntu/ |
| Docker Desktop | 想最快跑起来，带图形界面 | https://docs.docker.com/desktop/setup/install/windows-install/ |

WSL2 方式的第一步（管理员 PowerShell，装完重启）：

```powershell
wsl --install -d Ubuntu-22.04
```

然后在 Ubuntu 终端里按上面官方文档装 Engine，最后把当前用户加进 `docker` 组并重新打开终端。

> 装之前先确认 systemd 是开着的：WSL2 里的 Ubuntu 默认可能没启用，`sudo systemctl status docker` 会报「System has not been booted with systemd」。修法是在 `/etc/wsl.conf` 里加两行（`[boot]` 下 `systemd=true`），然后 Windows 里执行 `wsl --shutdown`，重开 Ubuntu 再装。

装完用三条命令验证：

```bash
docker version          # 要有 Client 和 Server 两段
docker compose version  # 要有版本号
docker run --rm hello-world
```

国内拉镜像慢的话，先配镜像加速器（WSL2 改 `/etc/docker/daemon.json`，Desktop 在 Settings → Docker Engine），再重启 Docker，否则 `hello-world` 也可能卡住。

**没有本机环境时的备选**

如果暂时不方便装（比如公司电脑没权限），可以先用在线环境练 Part 1~5：

| 平台 | 免费额度 | 说明 |
| --- | --- | --- |
| [iximiuz Labs](https://labs.iximiuz.com/) | 约每天 1~2 小时，1 个并发环境 | 浏览器里直接给一台预装 Docker 的 Linux 机器，体验最接近旧版在线 playground |
| [Google Cloud Shell](https://shell.cloud.google.com/) | 约每周 50 小时 | 自带 Docker，额度大，需要 Google 账号 |

两者都有会话时长限制、磁盘在会话结束时清空，只适合做单个实验。**阶段 A 要跑自己的全栈 compose，仍然必须在本机完成。**

**前置检查**

- [ ] 上面三条验证命令都通过
- [ ] 有 `部署/starter-kit` 目录
- [ ] 知道自己的前端是 React（Vite）还是 CRA，构建产物目录是 `dist` 还是 `build`

## 2. 任务清单

### 2.1 适配 starter-kit

这一步是把 workshop 学到的东西搬到自己的项目上。每条后面标了「对应官方哪一篇」，不确定时回去查那一篇，不要凭感觉写。

```powershell
cd d:\myfile\MY_CS61A\部署\starter-kit

# 1) 构建文件必须复制到前后端项目根目录并改名，否则 compose 的 build 找不到 Dockerfile
copy backend.Dockerfile ..\backend\Dockerfile
copy backend.dockerignore ..\backend\.dockerignore
copy frontend.Dockerfile ..\frontend\Dockerfile
copy frontend.dockerignore ..\frontend\.dockerignore
copy nginx.conf ..\frontend\nginx.conf

# 2) 生成 .env，改 FRONTEND_DIR / BACKEND_DIR 指向真实项目
copy .env.example .env
# 改 .env：FRONTEND_DIR / BACKEND_DIR 指向你的真实项目
```

- [ ] 前端 Dockerfile：node 构建 → nginx 托管静态文件（对应 workshop Part 2 + Part 9）
- [ ] 后端 Dockerfile：多阶段构建、非 root（healthcheck 不写在 Dockerfile 里，而是写在 compose 的 `healthcheck` 段）
- [ ] `nginx.conf`：`/api/` 反代到 `api:8080`，SSE 关 `proxy_buffering`
- [ ] PG / Redis 不映射宿主机端口
- [ ] api 对 PG / Redis 使用 `condition: service_healthy`（web 对 api 不需要，nginx 可以比后端先起）
- [ ] 后端有 `spring-boot-starter-actuator`，否则 compose 里的 `/actuator/health` 会一直 unhealthy，改成已有的 GET 接口

### 2.2 起全栈

workshop Part 8 里你已经敲过 `docker compose up`，这里只多了 `--build`（强制重建镜像）和 `-d`（后台运行）。`config` 是排错用的前置检查，不属于主流程。

```powershell
docker compose config          # 先校验语法和环境变量
docker compose up -d --build
docker compose ps              # api / postgres / redis 应为 healthy，web 为 Up
docker compose logs -f api     # 看后端是否连上 PG
```

### 2.3 验证持久化

回想 workshop Part 5 的实验：你当时是怎么证明数据真的存进卷里的？是 `restart`，还是把容器删掉？

`restart` 验证不了持久化——容器和它的可写层都还在，数据当然在。要删掉容器才能证明数据不在容器里。

```powershell
docker compose down            # 删容器，保留卷
docker compose up -d           # 重新创建容器
# 数据还在 → 说明确实落在 volume 上
```

如果 `down` + `up` 之后数据没了，说明数据写在了容器可写层（典型原因：PG 的 `PGDATA` 没挂到卷上）。这个错在阶段 A 看不出来，到阶段 B 上线后一次发布就丢库。

补充：`down` 默认保留卷，`down -v` 才连卷一起删。

## 3. 速查（学习顺序见第 0 节，这里是做的时候查阅用）

| 资源 | 看哪部分 | 判定 | 链接 |
| --- | --- | --- | --- |
| Docker 多阶段构建 | 整页（不长） | 必读 15min | https://docs.docker.com/build/building/multi-stage/ |
| Dockerfile 参考 | `RUN` `COPY` `WORKDIR` `ENV` `ARG` `USER` `HEALTHCHECK` | 查，不读 | https://docs.docker.com/reference/dockerfile/ |
| Compose 文件参考 | `build` `image` `ports` `volumes` `depends_on` `healthcheck` `networks` `environment` | 查，不读 | https://docs.docker.com/compose/compose-file/ |
| Compose 启动顺序 | 整页（很短） | 必读 10min | https://docs.docker.com/compose/how-tos/startup-order/ |
| 镜像构建最佳实践 | 整页 | 必读 15min | https://docs.docker.com/build/building/best-practices/ |
| Spring Boot 容器化 | 「Layered JAR」与「非 root」两节 | 必读 20min | https://docs.spring.io/spring-boot/reference/packaging/container-images/index.html |
| Vite 构建 | 只看输出目录那一段 | 查 | https://vitejs.dev/guide/build.html |
| Vite 环境变量 | 整页 | 必读 10min | https://vitejs.dev/guide/env-and-mode.html |
| Nginx 入门 | 静态托管与 `proxy_pass` 示例 | 查 | https://nginx.org/en/docs/beginners_guide.html |
| Nginx proxy 模块 | 搜 `proxy_buffering` 那一节 | 查 | https://nginx.org/en/docs/http/ngx_http_proxy_module.html |
| 12-Factor App | 全部 | 以后再说 | https://12factor.net/ |

## 4. 成果物

| 成果 | 形式 | 放在哪 | 完成标准 |
| --- | --- | --- | --- |
| 可复现的全栈 compose | 代码 | `starter-kit/` | 新机器照 README 能起 |
| 一页架构图 | 图（Mermaid / 手绘） | 本文件下方 | 能标出流量走向和端口 |
| 指标记录表 | 表格 | 本文件第 6 节 | 五个数字都有值 |
| 命令速查卡 | 自己写的 10 条命令 | 本文件第 6 节 | 不看文档能完成起停 |
| 踩坑记录 | 现象 → 原因 → 修法 | 本文件第 7 节 | 至少 2 条 |

## 5. 验收标准（必须带数字）

- [ ] 全新环境从 clone 到浏览器可访问 **≤ 30 分钟**（记录实际耗时）
- [ ] `docker compose down` 再 `up -d` 后数据、上传文件**都在**
- [ ] 前端镜像 **< 50MB**，后端镜像 **< 300MB**
- [ ] `docker compose ps` 中 api / postgres / redis 为 `healthy`，web 为 `Up`（web 没有 healthcheck）
- [ ] 浏览器访问 `http://localhost` 能打开页面；`curl localhost/api/actuator/health` 返回 200（nginx 会把 `/api` 前缀剥掉再转给后端）

## 6. 我的记录（执行时填，这就是可复习的部分）

**指标表**

| 指标 | 实测值 | 测量方式 |
| --- | --- | --- |
| 前端镜像大小 | | `docker images` |
| 后端镜像大小 | | `docker images` |
| `up -d` 到全部 healthy 的耗时 | | 掐表 |
| 空闲时四容器总内存 | | `docker stats --no-stream` |
| 从零复现总耗时 | | 掐表 |

**命令速查（自己敲一遍再写，别复制）**

```text
1. 校验配置：
2. 起全栈：
3. 看健康：
4. 看日志：
5. 重启单个服务：
6. 重建镜像：
7. 进容器：
8. 查卷：
9. 停但保留数据：
10. 连数据卷一起删（慎用）：
```

**架构图（补在这里）**

```mermaid
flowchart LR
  U[浏览器] -->|HTTP_PORT 默认 80| W[web: nginx]
  W -->|/api 前缀被剥掉| A[api:8080]
  A --> P[(postgres)]
  A --> R[(redis)]
```

## 7. 踩坑记录

| 现象 | 原因 | 修法 |
| --- | --- | --- |
| | | |

## 8. 复盘三问

1. 整个流程里最慢/最容易错的是哪一步？为什么？
2. 如果删掉哪一个配置，系统会立刻坏？这说明它是关键路径上的什么？
3. 下次从零再做一遍，能省掉哪一步？

## 9. 进入阶段 B 的准入门槛

- [ ] 换一台机器（或删掉所有容器和卷）能 30 分钟内复现
- [ ] 五个数字有记录，且知道怎么优化
- [ ] 能手画架构图并讲清每一跳
