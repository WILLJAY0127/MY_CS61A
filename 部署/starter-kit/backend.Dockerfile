# 后端镜像（默认 Spring Boot + Maven + JDK 17）
# 复制到后端项目根目录并改名为 Dockerfile

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 先拷 pom，利用镜像层缓存，依赖不变时不重复下载
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
RUN addgroup -S app && adduser -S app -G app

WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

USER app
EXPOSE 8080

# MaxRAMPercentage 让 JVM 感知容器内存限制，避免按宿主机内存算堆
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Duser.timezone=Asia/Shanghai", "-jar", "/app/app.jar"]
