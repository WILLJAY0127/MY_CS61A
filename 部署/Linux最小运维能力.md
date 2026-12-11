---
title: Linux 最小运维能力
tags:
  - 类型/方案设计
  - 领域/部署
  - 领域/学习方法
  - 场景/个人项目
  - 状态/进行中
created: 2026-12-10
updated: 2026-12-10
---

# Linux 最小运维能力

> **一句话结论**：Linux 不用「学完再用」。只需要一个「机器上有真实数据、挂了会着急」的场景，加一份像 Docker workshop 那样每天一站的参考点，按 4 周每天 1 小时推进。验收标准不是「看完多少章」，而是「连续 4 周每周登录 ≥3 次，且真的独立处理过一次故障」。

## 执行摘要

| 项 | 结论 |
| --- | --- |
| 目标 | 能独立运维一台跑着自己系统的 Linux 服务器（不是考证、不是内核开发） |
| 机器 | 1 台云主机，2C2G，Ubuntu 22.04，**与部署阶段 B 共用同一台** |
| 时间 | 不额外分配。压在部署阶段 B/C 上，4 周每天 1 小时 |
| 主线参考点 | [Linux Upskill Challenge](https://linuxupskillchallenge.org/)（20 天，甄选后做 15 天） |
| 排障练习 | [SadServers](https://sadservers.com/)（4 周内做 3 个 Easy 场景） |
| 最大风险 | 国内云主机 + 域名需备案，**机器到手当天就提交**，否则 1~2 周空等 |
| 今天就能做的三步 | ①买机器 ②提交备案 ③读 Day 0 并按它装环境 |

## 一、先解决「没有场景」的问题

国内 Java 后端确实没有天然的 Linux 场景，这是事实，不用硬找。解法不是「等有场景」，而是**设计一个场景**。

判断标准只有一句：**这台机器挂了，你会不会着急？**

如果答案是「重装一下就好」，那它教不会你任何东西——你会一直用重装逃避排障。所以场景必须满足一条硬约束：

> **机器上放着真实数据，且不允许重装。**

三类可持续的场景，任选其一（推荐第一个）：

1. **把部署阶段 B 的那台机器当成唯一环境**：你的系统、数据库、备份都只在它上面。挂了就是线上挂了。
2. **个人知识库 / 笔记同步服务**：数据是你的，丢了心疼。
3. **给朋友或小团队用的一个小工具**：有外部用户，就有真实压力。

### 让场景主动找你的 5 件事

装完机器第一周就把这 5 件事配上，之后**问题会自己来找你**，不用你刻意找练习：

| 事项 | 配置 | 它会在什么时候找你 |
| --- | --- | --- |
| 每日备份 | `crontab` 跑 `pg_dump -Fc` | 某天发现备份文件是 0 字节 |
| 磁盘水位告警 | `df -h` > 80% 时发通知 | 日志把盘写满，服务起不来 |
| 证书到期提醒 | 剩余 < 14 天告警 | HTTPS 突然红锁 |
| 服务探活 | 每分钟 curl 一次健康接口 | 进程还在但接口 502 |
| 日志轮转 | `logrotate` | 一个日志文件长到 2G |

这 5 件事对应 Linux Upskill Challenge 的 Day 10（定时任务）、Day 18（日志轮转）、Day 9（网络）——**学完当天就能配，配完它就会给你制造真实问题**。

## 二、七块能力（这是「最小」的边界）

只学这七块，其余按需查。每块都标了对应的 Upskill Challenge 天数。

| # | 能力 | 具体内容 | 对应 Day |
| --- | --- | --- | --- |
| 1 | 文件与权限 | `ls/cd/find`、`chmod/chown`、`rwx` 含义、`umask`、属主与组 | 2, 11, 13, 14 |
| 2 | 进程与服务 | `ps/top`、`kill`、`systemctl start/stop/status/enable`、`journalctl -u` | 3, 7 |
| 3 | 网络 | `ss -lntp`、`curl`、`ping`、`ufw`、端口与监听地址 `0.0.0.0` vs `127.0.0.1` | 9 |
| 4 | 存储 | `df -h`、`du -sh`、挂载、inode 耗尽 | 1, 19 |
| 5 | 包管理 | `apt update/install`、源、`dpkg -l` | 4, 15 |
| 6 | Shell | 管道 `\|`、重定向 `>`/`>>`/`2>&1`、`grep/awk/sed`、写一个 `.sh` 并 `chmod +x` | 8, 20 |
| 7 | 排障四象限 | CPU（`top`）、内存（`free -h`、OOM）、磁盘（`df`/`du`）、网络（`ss`/`curl`） | 1, 7, 9, 18 |

**排障四象限是最重要的**。线上出问题，99% 落在「CPU 满了 / 内存不够 / 磁盘满了 / 网络不通」这四格里。学 Linux 的终点不是记住命令，是**看到现象能在 30 秒内定位到哪一格**。

## 三、4 周安排（与部署阶段 B 合流）

不额外分配时间。每周的 Linux 内容就是这周部署任务需要的那部分。

| 周 | Linux Upskill Challenge | 与部署合流的地方 | 产出 |
| --- | --- | --- | --- |
| 第 1 周 | Day 0~4：弄机器、ssh、基础命令、apt、文件结构 | **Day 0 就是买机器 + 装环境**，与阶段 B 第 1 步完全重合 | 一台能 ssh 的机器，`uptime`/`free`/`df` 会看 |
| 第 2 周 | Day 6~9：vim、systemd 服务、grep/管道、网络与防火墙 | **Day 7 把 Apache2 换成你自己的服务**，配成 systemd 单元 | 自己的服务能用 `systemctl` 管，`ss -lntp` 能看到端口 |
| 第 3 周 | Day 10、13、14、16：cron、用户组、权限、tar | **Day 10 写备份定时任务，Day 16 打包备份文件**，与阶段 B 备份脚本重合 | 每日自动备份 + 权限正确（备份文件不能 777） |
| 第 4 周 | Day 18、20 + SadServers 3 个 Easy 场景 | **Day 18 配 logrotate，Day 20 写部署脚本** | 日志不再爆盘 + 一个能一键部署的 `.sh` |

4 周结束后，你的机器上应该有：一个 systemd 管的服务、一个每日备份的 cron、一个 logrotate 配置、一个部署脚本。**这四样东西就是「运维能力」的物证**，比任何证书都实在。

## 四、参考点（像 Docker workshop 一样每天一站）

### 4.1 主线：Linux Upskill Challenge

入口：https://linuxupskillchallenge.org/

**为什么选它**——它和 Docker 官方 workshop 是同一个物种：

- 免费、开源、**不需要注册、不需要订阅**
- 明确按天切分，每天 1~2 小时，**不会给你一个 300 页的 PDF 让你自己排**
- **Day 0 专门教你怎么弄一台服务器**（AWS / Azure / GCP / Oracle / DigitalOcean / Linode / Vultr / 本地 VM 全给了步骤），解决了「我没有机器」这个卡点
- 每课末尾都附 **curated 外部链接**，想深入有去处，不想深入也不影响第二天
- 每月第一个周一重新开一轮，随时可以插进去

**先读这一页**：https://linuxupskillchallenge.org/how-this-works/ —— FAQ，讲清楚节奏和预期，5 分钟。

### 4.2 20 天甄选：做 15 天，跳过 1 天

不是每天都值得做。下面是甄选结果，判断依据见 [技术文档甄选准则](../杂的文/方法/技术文档甄选准则.md)。

| Day | 主题 | 判定 | 理由 |
| --- | --- | --- | --- |
| [0](https://linuxupskillchallenge.org/00/) | 弄一台服务器 | **必做** | 和阶段 B 第 1 步重合，顺便解决「没机器」 |
| [1](https://linuxupskillchallenge.org/01/) | 认识服务器 `ssh/ls/uptime/free/df/uname` | **必做** | 排障四象限的第一次接触 |
| [2](https://linuxupskillchallenge.org/02/) | 基本导航 + `man` | **必做** | `man` 是后面所有「按需查」的基础 |
| [3](https://linuxupskillchallenge.org/03/) | `sudo`、时区、hostname | **必做** | 时区错了日志时间全错，很常见的坑 |
| [4](https://linuxupskillchallenge.org/04/) | `apt` + 文件结构 + `auth.log` | **必做** | 装软件 + 知道日志在哪 |
| [5](https://linuxupskillchallenge.org/05/) | `more/less`、dotfiles、history、nano | 速览 | 10 分钟扫一眼即可 |
| [6](https://linuxupskillchallenge.org/06/) | `vim` 最小够用 + `vimtutor` | **必做** | 服务器上没有图形编辑器，`vimtutor` 敲 30 分钟就够 |
| [7](https://linuxupskillchallenge.org/07/) | 服务与 systemd（原文装 Apache2） | **必做** | **换成你自己的服务**，这一步价值最大 |
| [8](https://linuxupskillchallenge.org/08/) | `grep/awk/sed` 与管道 | **必做** | 查日志的核心技能 |
| [9](https://linuxupskillchallenge.org/09/) | `ss` 看端口、`ufw` 防火墙 | **必做** | 502 / 连不上，一半问题在这 |
| [10](https://linuxupskillchallenge.org/10/) | `cron` / `at` / systemd timer | **必做** | 备份定时任务就靠它 |
| [11](https://linuxupskillchallenge.org/11/) | `locate/find/which` | 速览 | 会 `find -name` 就够 |
| [12](https://linuxupskillchallenge.org/12/) | SFTP 传文件 | 按条件 | 实际更常用 `scp` / `rsync`，知道有这回事即可 |
| [13](https://linuxupskillchallenge.org/13/) | 用户与组 | **必做** | 服务不能用 root 跑，必须会建用户 |
| [14](https://linuxupskillchallenge.org/14/) | 权限 | **必做** | `Permission denied` 是最高频报错 |
| [15](https://linuxupskillchallenge.org/15/) | 软件仓库 / PPA | 按条件 | 只在装第三方软件时用 |
| [16](https://linuxupskillchallenge.org/16/) | `tar` / `gzip` | **必做** | 备份和传文件都要用 |
| [17](https://linuxupskillchallenge.org/17/) | 源码编译安装 | **跳过** | 现代部署用包管理和容器，编译安装基本用不上 |
| [18](https://linuxupskillchallenge.org/18/) | 日志、监控、`logrotate` | **必做** | 不配就等着磁盘被写满 |
| [19](https://linuxupskillchallenge.org/19/) | inode、软硬链接 | 按条件 | 遇到「磁盘没满但写不进去」时再回来读 |
| [20](https://linuxupskillchallenge.org/20/) | Shell 脚本 | **必做** | 部署脚本、备份脚本都是它 |

**时间账**：15 天必做 × 约 1.5 小时 ≈ 22 小时，摊到 4 周每天不到 1 小时，符合预期。

### 4.3 排障练习：SadServers

入口：https://sadservers.com/

Upskill Challenge 教你「怎么配」，但**真实故障是「别人配坏了让你查」**。SadServers 补的就是这一环：浏览器里给你一台真 VM，场景是坏的，你用命令查，**修好了平台自动判定通过**。

- 不需要注册就能试，免费层每天有次数限制，够用
- 场景按难度分 Easy / Medium / Hard，按技术分 bash / systemd / 网络 / DNS / 存储 / SSH / 防火墙 / Nginx / PostgreSQL / Redis / Docker / K8s
- 每个场景有 hint，卡住不会完全没法动

**4 周内只做 3 个 Easy**，别贪多。挑和你的系统相关的：磁盘被写满类、服务起不来类、端口不通类。

### 4.4 字典（只查不读）

| 资源 | 用途 | 怎么用 |
| --- | --- | --- |
| [TLCL 免费 PDF](https://linuxcommand.org/tlcl.php) | 最经典的 Linux 命令行入门书 | **只读前两部分**（学习 shell / 配置环境），后面当参考 |
| [man7.org](https://man7.org/linux/man-pages/) | 官方 man 页在线版 | 搜命令名，看 SYNOPSIS 和 EXAMPLES |
| [tldr](https://tldr.sh/) | man 的「人话版」 | `tldr tar` 直接给 5 个常用例子，比 man 快 |
| [Ubuntu Server Guide](https://ubuntu.com/server/docs) | 官方服务器文档 | 配 nginx / ufw / 用户时查具体步骤 |
| [systemd.service 手册](https://www.freedesktop.org/software/systemd/man/latest/systemd.service.html) | 写 unit 文件时查 | 只查 `ExecStart`、`Restart`、`User`、`WorkingDirectory` 这几个字段 |

### 4.5 明确别读（看了浪费时间）

| 内容 | 为什么别读 |
| --- | --- |
| 鸟哥的 Linux 私房菜（全本） | 上千页，一半是桌面环境、X Window、老版本命令，与服务器运维无关 |
| RHCSA / LPIC 教材 | 为考证设计，考纲里大量内容（SELinux 细枝末节、打印服务、GRUB 修复）你一辈子用不上 |
| 视频课（几十小时那种） | 节奏不由你控制，且看完记不住；命令行技能只能靠手敲 |
| 内核源码 / `make menuconfig` | 那是内核开发方向，与运维是两条路 |
| 各种「Linux 命令大全 1000 例」 | 没有场景的命令记不住，用 `tldr` 按需查即可 |

**一个判断法**：凡是「先讲 20 页历史，再讲怎么用」的资料，关掉。凡是「打开终端，第一条命令是这个」的资料，留下。

## 五、验收标准

不看「学了多少」，看「留下了什么」。

- [ ] 一台云主机，能免密 ssh 登录，`uptime` / `free -h` / `df -h` 能读懂
- [ ] 自己的服务配成 systemd 单元，`systemctl status` 显示 `active (running)`，`journalctl -u 服务名` 能看到日志
- [ ] `ss -lntp` 能看到服务端口，并知道它监听的是 `0.0.0.0` 还是 `127.0.0.1`
- [ ] 有一个每日备份的 cron，`crontab -l` 能看到，且备份文件非空、权限不是 777
- [ ] 有一个 `logrotate` 配置，日志按天切割
- [ ] 有一个能一键部署的 `.sh`，`chmod +x` 后可执行
- [ ] SadServers 完成 3 个 Easy 场景
- [ ] **连续 4 周每周登录 ≥3 次，`history` 能作为证据**
- [ ] 至少独立处理过 1 次真实故障，并写进第七节

最后两条是核心。前七条是「配置出来了」，后两条是「能力长出来了」。

## 六、我的记录

每完成一天填一行。**不填不算完成**——三个月后你只会记得这张表。

| 日期 | Day | 做了什么 | 卡在哪 | 用时 |
| --- | --- | --- | --- | --- |
|  |  |  |  |  |
|  |  |  |  |  |
|  |  |  |  |  |

## 七、踩坑记录

格式固定：**现象 → 排查过程 → 根因 → 修法 → 下次怎么提前发现**。这一节比前六节都值钱。

### 坑 1：
- 现象：
- 排查：
- 根因：
- 修法：
- 下次：

## 八、复盘三问

4 周结束后回答这三个问题，答案写在这里：

1. **哪一类故障我处理得最慢？**（对应七块能力里的哪一块没补上）
2. **哪条命令我是「背下来」而不是「理解」的？**（去读它的 man）
3. **如果现在机器挂了，我能在 10 分钟内恢复吗？**（不能，就说明备份/脚本还不到位）
