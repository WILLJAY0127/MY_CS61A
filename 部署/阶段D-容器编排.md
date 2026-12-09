# 阶段 D：容器编排（选做）

> 对应总计划：[部署能力提升计划](部署能力提升计划.md)
> 时间：第 7~8 周 ｜ 前置：阶段 C 验收全部通过
> 本阶段目标：**把项目里的一个服务迁到 k3s，并说清楚「为什么只迁一个」。**

## 1. 前置条件

- [ ] 阶段 C 已完成，compose 能稳定运行
- [ ] 有一台 2C4G 以上的机器（本地虚拟机或云主机）
- [ ] 接受「K8s 会增加复杂度，不是升级就一定更好」

## 2. 任务清单

### 2.1 起 k3s

```bash
curl -sfL https://get.k3s.io | sh -
sudo kubectl get nodes
```

- [ ] 单节点 Ready
- [ ] 会用 `kubectl get / describe / logs / exec`

### 2.2 迁一个服务（建议后端 API）

```bash
kubectl create deployment api --image=registry/api:<sha>
kubectl expose deployment api --port=8080
kubectl get pods,svc
```

- [ ] Deployment + Service 跑通
- [ ] 配置用 ConfigMap，密码用 Secret
- [ ] 加 liveness / readiness 探针（路径、初始延迟、超时要合理）

### 2.3 Ingress + 证书

- [ ] 装 Ingress Controller（k3s 自带 Traefik 可直接用）
- [ ] Ingress 指向 `api` Service
- [ ] cert-manager 签发证书，复用已有域名

### 2.4 HPA

```bash
kubectl autoscale deployment api --cpu-percent=60 --min=1 --max=3
kubectl get hpa -w
```

- [ ] 压测时能看到副本数从 1 → 3
- [ ] 资源 requests/limits 设置合理（否则 HPA 不生效）

## 3. 参考资料（只看这几节）

| 资源 | 看哪部分 | 链接 |
| --- | --- | --- |
| ★ Kubernetes 官方 Tutorial | Pod / Deployment / Service | https://kubernetes.io/docs/tutorials/ |
| ★ k3s Quick-Start | 安装、卸载、kubeconfig | https://docs.k3s.io/quick-start |
| K8s 探针 | liveness / readiness / startup 区别 | https://kubernetes.io/docs/tasks/configure-pod-container/configure-liveness-readiness-startup-probes/ |
| K8s 资源管理 | requests / limits | https://kubernetes.io/docs/concepts/configuration/manage-resources-containers/ |
| HPA 文档 | 指标、扩缩容行为 | https://kubernetes.io/docs/tasks/run-application/horizontal-pod-autoscale/ |
| Ingress 文档 | 路由规则 | https://kubernetes.io/docs/concepts/services-networking/ingress/ |
| cert-manager | 自动签发与续期 | https://cert-manager.io/docs/ |
| Helm 文档 | chart 结构、values | https://helm.sh/docs/ |
| kubectl 速查 | 常用命令 | https://kubernetes.io/docs/reference/kubectl/quick-reference/ |

## 4. 成果物

| 成果 | 形式 | 放在哪 | 完成标准 |
| --- | --- | --- | --- |
| 迁移清单 | YAML | `部署/k8s/` | 能 `kubectl apply -f` 重建 |
| 排障速查卡 | 命令 + 判断方法 | 本文件第 6 节 | 遇到 CrashLoop 能按步骤查 |
| 扩容记录 | 表格/截图 | 本文件第 6 节 | 有扩容前后副本数与 P95 |
| 「为什么不用 K8s」结论 | 一段话 | 本文件第 8 节 | 有判断依据，不是跟风 |

## 5. 验收标准

- [ ] 能用 `kubectl describe / logs / exec` 定位一个 CrashLoopBackOff
- [ ] 探针配错时能说出会发生什么（反复重启 / 不接流量）
- [ ] 压测触发 HPA，副本数按预期变化
- [ ] 能讲清「这个项目当前为什么不需要 K8s」，或「哪一部分需要」

## 6. 我的记录（可复习）

**kubectl 排障速查（自己写）**

```text
1. 看 Pod 状态：
2. 看事件（最有用）：
3. 看容器日志：
4. 进容器：
5. 看 Service 有没有 endpoints：
6. 看资源占用：
7. 看 HPA 状态：
```

**扩容记录**

| 场景 | 副本数 | P95 | CPU |
| --- | --- | --- | --- |
| 压测前 | | | |
| 压测中 | | | |
| 压测后回落 | | | |

**迁移踩坑**

| 现象 | 原因 | 修法 |
| --- | --- | --- |
| | | |

## 7. 复盘三问

1. 迁到 K8s 后，哪些事情变简单了、哪些变复杂了？各举一个具体例子。
2. 探针如果配成「只要进程活着就算健康」，会漏掉什么故障？
3. 如果团队只有你一个人维护，你会选 compose 还是 k3s？为什么？

## 8. 「这个项目要不要 K8s」结论

```text
（填：当前规模 ___，瓶颈在 ___，compose 能满足 ___，
  需要 K8s 的信号是 ___，所以现在选择 ___）
```

> 面试时这句话比「我会 K8s」有说服力得多。
