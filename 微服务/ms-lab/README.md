# ms-lab：三个服务，用来「看见」微服务

对应 [微服务感知训练计划](../微服务感知训练计划.md) 的实验 1、2、5。

```
gateway(9000) ──lb──> order-service(8081) ──Feign/lb──> inventory-service(8082, 8083)
```

## 启动顺序

```powershell
# 1. 基础设施（Nacos / Zipkin / PG / Redis）
cd d:\myfile\MY_CS61A\微服务\infra
docker compose up -d

# 2. 编译
cd d:\myfile\MY_CS61A\微服务\ms-lab
mvn -q -DskipTests package

# 3. 起三个服务（三个终端）
java -jar inventory-service\target\inventory-service-0.0.1-SNAPSHOT.jar
java -jar inventory-service\target\inventory-service-0.0.1-SNAPSHOT.jar --server.port=8083
java -jar order-service\target\order-service-0.0.1-SNAPSHOT.jar
java -jar gateway-service\target\gateway-service-0.0.1-SNAPSHOT.jar
```

Nacos 控制台确认三个服务都注册：http://localhost:8848/nacos

## 实验 1：负载均衡与实例下线

```powershell
# 连续调用 10 次，看 servedBy 在 8082 / 8083 之间轮询
1..10 | ForEach-Object { curl.exe -s http://localhost:9000/inventory/A100 }
```

停掉 8083（终端 Ctrl+C）后继续调用：

- 前几秒仍可能报错或超时——这是 Nacos 心跳未超时、实例未剔除的窗口
- 之后流量自动切到 8082
- 观察：空窗期多长，由 `heart-beat-timeout`、`ip-delete-timeout` 决定

## 实验 2：重试风暴

```powershell
# 清零计数
curl.exe -s -X POST http://localhost:8082/inventory/reset
curl.exe -s -X POST http://localhost:8083/inventory/reset  # 两个实例分别重置

# 发一次下单，让库存接口慢 2s（上游读超时 1s、重试 3 次）
curl.exe -s http://localhost:9000/order/A100?delayMs=2000

# 看两个实例各被打了几次
curl.exe -s http://localhost:8082/inventory/stats
curl.exe -s http://localhost:8083/inventory/stats
```

预期：**一次用户请求，库存接口共收到 3 次调用**，总耗时约 3 秒多。

结论：QPS 100 时，下游实际承受 300 QPS；本来快挂的服务会被重试直接压垮。修复顺序是三件事——单次重试 + 接口幂等 + 熔断。

改回安全配置：把 `FeignConfig` 里 `Retryer.Default` 的 maxAttempts 改成 1。

## 实验 5：链路追踪

```powershell
curl.exe -s http://localhost:9000/order/A100
```

打开 http://localhost:9411，选 `order-service`，找到刚才那条 trace：

- 一次请求跨了 gateway → order → inventory 三跳，共用同一个 traceId
- 把 `delayMs` 调成 2000，能直接看到耗时堆在 inventory 那一跳
- 问自己：没有 trace 时，靠什么判断是哪个服务慢

## 实验 3 的入口

`GET /inventory/crash` 稳定返回 500，可以配合 Sentinel 或 Resilience4j 触发熔断。本章先不接熔断组件，等实验 1、2 跑完再加。
