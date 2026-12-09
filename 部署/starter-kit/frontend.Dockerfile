# 前端镜像（默认 Node 20 + nginx 托管静态文件）
# 复制到前端项目根目录并改名为 Dockerfile
# 同时把 nginx.conf 复制到前端项目根目录

FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .

# 构建期变量：Vite 用 VITE_ 前缀，CRA 用 REACT_APP_ 前缀（按需加）
ARG VITE_API_BASE_URL=/api
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}

# Vite 产物是 dist，CRA 产物是 build，统一成 dist 再交给 nginx
RUN npm run build && (test -d dist || mv build dist)

FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
