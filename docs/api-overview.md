# API Overview

## 鉴权

- `POST /api/auth/login`
  请求：`{ username, password }`
  返回：`{ token, userId, displayName }`

## 简历

- `POST /api/resumes/upload`
  表单字段：`file`
  返回：`{ resumeId, fileName, parseStatus }`
- `GET /api/resumes/{resumeId}`
  返回结构化简历摘要与预览地址
- `GET /api/resumes/{resumeId}/preview`
  返回 PDF 文件流

## JD 与分析

- `POST /api/jobs`
  请求：`{ title, company, jdText }`
  返回：`{ jobId, keywords, hardRequirements, bonusPoints, responsibilities }`
- `POST /api/analysis/run`
  请求：`{ resumeId, jobId }`
  返回：`{ analysisId, score, summary, keywordMatches, gaps, highlights, risks, suggestions }`
- `GET /api/analysis/{analysisId}`

## Agent

- `POST /api/agent/chat/stream`
  请求：`{ analysisId, conversationId?, message }`
  SSE 事件：
  - `delta`
  - `tool_start`
  - `tool_result`
  - `done`
  - `error`
- `GET /api/agent/conversations?analysisId=`
- `GET /api/agent/conversations/{id}/messages`
