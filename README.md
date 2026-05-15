# AI 求职辅导 Agent

一个面向大学生和实习生的中文求职辅导全栈项目，支持 `PDF 简历上传`、`JD 录入与提取`、`岗位匹配分析`、`Agent 追问` 和 `工具轨迹展示`。

项目重点不是普通聊天框，而是把 `单 Agent + 多工具工作流` 做成了完整闭环：
- 上传简历后解析为结构化内容
- 输入目标岗位 JD 后生成匹配报告
- 继续追问时由 Agent 自动选择工具完成改写、自我介绍和面试题生成
- 未配置模型环境变量时，自动切换到本地回退模式，仓库开箱可演示

## 核心功能

- 演示账号登录
- 文本型 PDF 简历上传、解析与预览
- Java 后端实习 JD 提取与关键词分析
- 匹配分、缺口、亮点、风险和建议报告生成
- Agent 追问与工具调用轨迹展示
- 会话历史查询
- 本地回退模式下完整演示 Agent 链路

## 技术栈

- 后端：Spring Boot 3.5.x、Spring Security、JWT、MyBatis-Plus、MySQL、Redis、PDFBox、Spring AI
- 前端：Vue 3、Vite 4、Pinia、Vue Router、Element Plus、ECharts

## 环境要求

- Java 17+
- Node.js 16.13.1+
- MySQL 5.7+
- Redis 5+

## 本机 MySQL / Redis 配置

- MySQL：`127.0.0.1:3306`
- 数据库：`qiuzhi_agent`
- 用户名：`root`
- 密码：`123456`
- Redis：`127.0.0.1:6379`

项目按标准账号密码连接方式运行，不依赖 `--skip-grant-tables` 之类的特殊模式。

## 初始化数据库

```powershell
cd D:\working\qiuzhi
& 'D:\MYSQL\bin\mysql.exe' -h 127.0.0.1 -P 3306 -u root -p123456 < init.sql
```

## 环境变量

项目默认读取系统环境变量，也可以参考 `.env.example` 手动配置：

```env
MYSQL_HOST=127.0.0.1
MYSQL_PORT=3306
MYSQL_DB=qiuzhi_agent
MYSQL_USERNAME=root
MYSQL_PASSWORD=123456
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
APP_JWT_SECRET=change-this-secret
AI_BASE_URL=
AI_API_KEY=
AI_MODEL=
```

如果没有配置 `AI_BASE_URL / AI_API_KEY / AI_MODEL`，系统会自动切换到本地回退模式，仍可完整演示 Agent 工作流。

## 启动方式

### 后端

```powershell
$env:JAVA_HOME='D:\jdk'
$env:Path="$env:JAVA_HOME\bin;" + $env:Path
cd D:\working\qiuzhi\backend
.\mvnw.cmd spring-boot:run
```

### 前端

```powershell
cd D:\working\qiuzhi\frontend
npm install
npm run dev
```

访问地址：

- 前端：`http://localhost:5173/index.html#/login`
- 后端健康检查：`http://localhost:8080/actuator/health`

演示账号：

- 用户名：`demo`
- 密码：`123456`

## 初始化与启动顺序

1. 启动本机 MySQL 和 Redis
2. 执行 `init.sql` 初始化数据库和演示账号
3. 启动后端
4. 启动前端
5. 打开 `http://localhost:5173/index.html#/login`

## 测试命令

### 后端

```powershell
$env:JAVA_HOME='D:\jdk'
$env:Path="$env:JAVA_HOME\bin;" + $env:Path
cd D:\working\qiuzhi\backend
.\mvnw.cmd test
```

### 前端

```powershell
cd D:\working\qiuzhi\frontend
npm run test
npm run build
```

## 项目截图

### 登录页

![登录页](docs/screenshots/login.png)

### 工作台

![工作台](docs/screenshots/workspace.png)

### 分析报告页

![分析报告页](docs/screenshots/analysis.png)

## 文档

- 接口概览：`docs/api-overview.md`
- 演示脚本：`docs/demo-script.md`
- 简历项目描述：`docs/resume-project-copy.md`

## 后续规划

- 支持 Word 简历导入
- 支持 OCR 扫描版简历
- 支持多 JD 对比分析
- 支持求职知识库与 RAG 增强
