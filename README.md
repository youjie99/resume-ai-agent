# 基于 LLM 与 RAG 的智能简历优化智能体

企业级简历优化系统，采用 Vue 3、Spring Boot 3、LangChain4j、Agent Router、RAG、Milvus、MinIO、Redis 与 MySQL 构建。

## 系统架构

```mermaid
flowchart TB
    U["用户"] --> N["Nginx / Vue 3"]
    N --> API["Spring Boot API"]
    API --> ROUTER["LangChain4j Agent Router"]
    ROUTER --> RA["Resume Agent"]
    ROUTER --> JA["JD Agent"]
    ROUTER --> ATS["ATS Agent"]
    ROUTER --> OA["Optimization Agent"]
    ROUTER --> IA["Interview Agent"]
    ROUTER --> CA["RAG Assistant"]

    RA --> LLM["DeepSeek / OpenAI-Compatible LLM"]
    JA --> LLM
    OA --> LLM
    IA --> LLM
    CA --> LLM

    RA --> OCR["PDFBox / POI / OCR"]
    OA --> RAG["RAG Retrieval"]
    IA --> RAG
    CA --> RAG
    RAG --> MV["Milvus"]

    API --> DB["MySQL"]
    API --> REDIS["Redis"]
    API --> MINIO["MinIO"]
    API --> METRICS["Actuator / Micrometer"]
    METRICS --> PROM["Prometheus"]
    PROM --> GRAFANA["Grafana"]
```

## 一键启动

准备条件：

- Docker Desktop，Windows 环境启用 WSL 2。
- Docker 至少分配 2 核 CPU、8 GB 内存。
- 前端目录位于 `D:\aiagent\rusume\resume-ai-web`，后端目录位于 `D:\aiagent\resume-ai-agent`。

在后端目录执行：

```powershell
Copy-Item .env.example .env
notepad .env
docker compose up -d --build
docker compose ps
```

必须在 `.env` 中替换：

- `DEEPSEEK_API_KEY`
- `JWT_SECRET`
- MySQL、Redis、MinIO 与 Grafana 的默认密码

首次启动需要下载并构建多个镜像，Milvus 启动时间通常长于普通服务。`frontend` 会等待后端 readiness 探针通过后再启动。

## 服务入口

| 服务 | 地址 | 用途 |
|---|---|---|
| Web 应用 | `http://localhost` | 用户访问入口 |
| 后端 API | `http://localhost:8080` | 本地接口调试 |
| MinIO Console | `http://localhost:9001` | 简历文件管理 |
| Prometheus | `http://localhost:9095` | 指标查询 |
| Grafana | `http://localhost:3000` | 监控大盘 |

Grafana 启动后会自动配置 Prometheus 数据源，并加载 `Resume AI Overview` 大盘。该大盘展示：

- 后端在线状态
- HTTP 请求速率与 P95 延迟
- 各 Agent 的调用量、成功/失败状态
- 各 Agent 的平均执行时间

## 健康检查与排错

查看服务状态：

```powershell
docker compose ps
docker compose logs -f backend
docker compose logs -f milvus
```

后端管理端口 `9090` 仅在 Compose 内部网络开放：

- `/actuator/health/liveness`
- `/actuator/health/readiness`
- `/actuator/prometheus`

业务响应会携带 `X-Trace-Id`。出现 500 错误时，可使用该 ID 在后端日志中定位完整调用链。

## 本地开发

后端要求 JDK 17：

```powershell
$env:JAVA_HOME = "D:\java17"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd clean test
.\mvnw.cmd -pl resume-ai-server -am spring-boot:run
```

前端：

```powershell
npm install
npm run dev
```

默认前端开发地址为 `http://localhost:5173`，默认 API 地址为 `http://localhost:8080`。

## 数据持久化

Compose 使用命名卷保存 MySQL、Redis、MinIO、Milvus、Prometheus 与 Grafana 数据。Flyway 会自动创建和升级：

- 用户表
- 简历记录表
- 面试记录表
- 知识库文档表

生产环境建议进一步接入 HTTPS、密钥管理服务、数据库备份与告警通知。
