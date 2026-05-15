<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import http from '../services/http'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const analysis = ref(null)
const loading = ref(false)
const chartRef = ref(null)
const chartInstance = ref(null)
const chatForm = reactive({
  message: '',
})
const currentConversationId = ref(null)
const chatMessages = ref([])
const toolTraces = ref([])
const quickQuestions = [
  '帮我把项目经历改得更像 Java 后端实习',
  '这个 JD 我最缺什么',
  '给我 5 个面试官可能会问的问题',
  '给我一段 1 分钟自我介绍',
]

const scoreStyle = computed(() => {
  const score = analysis.value?.score || 0
  if (score >= 80) return '#1e9d61'
  if (score >= 60) return '#f08c28'
  return '#e45757'
})

const loadAnalysis = async () => {
  loading.value = true
  try {
    const res = await http.get(`/analysis/${route.params.id}`)
    analysis.value = res.data
    await nextTick()
    renderChart()
    await loadConversations()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}

const renderChart = () => {
  if (!chartRef.value || !analysis.value) {
    return
  }
  if (!chartInstance.value) {
    chartInstance.value = echarts.init(chartRef.value)
  }
  chartInstance.value.setOption({
    tooltip: {},
    radar: {
      radius: '66%',
      indicator: [
        { name: '关键词命中', max: 100 },
        { name: '项目相关度', max: 100 },
        { name: '教育基础', max: 100 },
        { name: '加分项', max: 100 },
      ],
      splitArea: {
        areaStyle: {
          color: ['rgba(31,111,235,0.04)', 'rgba(31,111,235,0.08)'],
        },
      },
    },
    series: [
      {
        type: 'radar',
        data: [
          {
            value: [
              Math.min(100, (analysis.value.keywordMatches?.length || 0) * 12 + 28),
              Math.min(100, (analysis.value.highlights?.length || 0) * 18 + 20),
              75,
              Math.min(100, (analysis.value.suggestions?.length || 0) * 15 + 20),
            ],
            areaStyle: {
              color: 'rgba(31,111,235,0.18)',
            },
            lineStyle: {
              color: '#1f6feb',
              width: 3,
            },
          },
        ],
      },
    ],
  })
}

const sendMessage = async (preset) => {
  const message = preset || chatForm.message.trim()
  if (!message) {
    return
  }
  chatMessages.value.push({ role: 'user', content: message })
  chatForm.message = ''
  const assistant = { role: 'assistant', content: '' }
  chatMessages.value.push(assistant)
  toolTraces.value = []

  try {
    const response = await fetch('/api/agent/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${authStore.token}`,
      },
      body: JSON.stringify({
        analysisId: Number(route.params.id),
        conversationId: currentConversationId.value,
        message,
      }),
    })
    if (!response.ok || !response.body) {
      throw new Error('对话请求失败')
    }
    const reader = response.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) {
        break
      }
      buffer += decoder.decode(value, { stream: true })
      const events = buffer.split('\n\n')
      buffer = events.pop() || ''
      for (const eventBlock of events) {
        const lines = eventBlock.split('\n')
        const eventName = lines.find((line) => line.startsWith('event:'))?.replace('event:', '').trim()
        const dataLine = lines.find((line) => line.startsWith('data:'))
        const data = dataLine ? dataLine.replace('data:', '').trim() : ''
        if (eventName === 'delta') {
          assistant.content += data
        } else if (eventName === 'tool_result') {
          try {
            const trace = JSON.parse(data)
            toolTraces.value.push(trace)
          } catch (error) {
            console.warn(error)
          }
        } else if (eventName === 'done') {
          try {
            currentConversationId.value = JSON.parse(data).conversationId
          } catch (error) {
            console.warn(error)
          }
        } else if (eventName === 'error') {
          throw new Error(JSON.parse(data).message)
        }
      }
    }
  } catch (error) {
    ElMessage.error(error.message || '发送失败')
  }
}

const loadConversations = async () => {
  const res = await http.get(`/agent/conversations?analysisId=${route.params.id}`)
  if (res.data?.length) {
    currentConversationId.value = res.data[0].id
    const messageRes = await http.get(`/agent/conversations/${currentConversationId.value}/messages`)
    chatMessages.value = messageRes.data || []
    const lastAssistant = [...chatMessages.value].reverse().find((item) => item.role === 'assistant')
    toolTraces.value = lastAssistant?.toolTrace || []
  }
}

onMounted(loadAnalysis)
</script>

<template>
  <div class="page-shell analysis-page">
    <header class="analysis-header">
      <div>
        <p class="muted">AI 求职报告</p>
        <h1>岗位匹配分析</h1>
      </div>
      <div class="header-actions">
        <el-button plain @click="router.push('/workspace')">返回工作台</el-button>
      </div>
    </header>

    <div v-loading="loading" class="analysis-grid" v-if="analysis">
      <div class="analysis-main">
        <section class="glass-card score-card">
          <div class="score-box">
            <div>
              <p class="muted">综合匹配度</p>
              <h2 :style="{ color: scoreStyle }">{{ analysis.score }} 分</h2>
              <p class="muted">{{ analysis.summary }}</p>
            </div>
            <div ref="chartRef" class="score-chart" />
          </div>
          <div class="summary-metrics">
            <div>
              <span>命中词</span>
              <strong>{{ analysis.keywordMatches.length }}</strong>
            </div>
            <div>
              <span>能力缺口</span>
              <strong>{{ analysis.gaps.length }}</strong>
            </div>
            <div>
              <span>风险项</span>
              <strong>{{ analysis.risks.length }}</strong>
            </div>
          </div>
        </section>

        <section class="glass-card report-card">
          <div class="report-grid">
            <article>
              <h3>关键词命中</h3>
              <ul>
                <li v-for="item in analysis.keywordMatches" :key="item">{{ item }}</li>
              </ul>
            </article>
            <article>
              <h3>能力缺口</h3>
              <ul>
                <li v-for="item in analysis.gaps" :key="item">{{ item }}</li>
              </ul>
            </article>
            <article>
              <h3>项目亮点</h3>
              <ul>
                <li v-for="item in analysis.highlights" :key="item">{{ item }}</li>
              </ul>
            </article>
            <article>
              <h3>风险项</h3>
              <ul>
                <li v-for="item in analysis.risks" :key="item">{{ item }}</li>
              </ul>
            </article>
          </div>
        </section>

        <section class="glass-card report-card">
          <div class="report-grid single-column">
            <article>
              <h3>优化建议</h3>
              <ul>
                <li v-for="item in analysis.suggestions" :key="item">{{ item }}</li>
              </ul>
            </article>
            <article>
              <h3>项目改写建议</h3>
              <p>{{ analysis.projectRewriteSuggestion }}</p>
            </article>
            <article>
              <h3>1 分钟自我介绍建议</h3>
              <p>{{ analysis.selfIntroSuggestion }}</p>
            </article>
          </div>
        </section>
      </div>

      <aside class="glass-card chat-card">
        <div class="chat-head">
          <div>
            <h2>Agent 追问</h2>
            <p class="muted">继续问项目改写、缺口分析、面试题和自我介绍。</p>
          </div>
        </div>

        <div class="quick-actions">
          <el-button v-for="item in quickQuestions" :key="item" round @click="sendMessage(item)">
            {{ item }}
          </el-button>
        </div>

        <div class="chat-window">
          <div v-for="(item, index) in chatMessages" :key="index" class="chat-item" :class="item.role">
            <div class="chat-bubble">{{ item.content }}</div>
          </div>
        </div>

        <div class="tool-trace">
          <h3>工具轨迹</h3>
          <div v-if="toolTraces.length" class="trace-list">
            <div v-for="(trace, index) in toolTraces" :key="index" class="trace-item">
              <strong>{{ trace.toolName }}</strong>
              <p>{{ trace.argsSummary }}</p>
              <p class="muted">{{ trace.resultSummary }}</p>
            </div>
          </div>
          <p v-else class="muted">对话后会显示 Agent 调用过的工具。</p>
        </div>

        <div class="chat-input">
          <el-input v-model="chatForm.message" type="textarea" :rows="3" placeholder="继续追问，比如：这个 JD 我最缺什么？" />
          <el-button type="primary" @click="sendMessage()">发送问题</el-button>
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.analysis-page {
  max-width: 1440px;
  margin: 0 auto;
}

.analysis-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.analysis-header h1 {
  margin: 8px 0 0;
  font-size: 34px;
}

.analysis-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(360px, 0.86fr);
  gap: 20px;
  align-items: start;
}

.analysis-main {
  display: grid;
  gap: 20px;
}

.score-card,
.report-card,
.chat-card {
  padding: 24px;
}

.score-box {
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 20px;
  align-items: center;
}

.score-box h2 {
  margin: 10px 0 12px;
  font-size: 54px;
}

.score-chart {
  height: 260px;
}

.summary-metrics {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin-top: 12px;
}

.summary-metrics div {
  padding: 16px;
  border-radius: 16px;
  background: rgba(24, 34, 48, 0.04);
}

.summary-metrics span {
  display: block;
  color: #5d6b7f;
}

.summary-metrics strong {
  display: block;
  margin-top: 6px;
  font-size: 28px;
}

.report-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
}

.report-grid.single-column {
  grid-template-columns: 1fr;
}

.report-grid article {
  padding: 18px;
  border-radius: 18px;
  background: rgba(31, 111, 235, 0.05);
}

.report-grid h3 {
  margin: 0 0 12px;
}

.report-grid ul {
  margin: 0;
  padding-left: 20px;
}

.chat-head h2 {
  margin: 0;
}

.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 20px 0;
}

.chat-window {
  min-height: 320px;
  max-height: 420px;
  overflow: auto;
  padding-right: 6px;
}

.chat-item {
  display: flex;
  margin-bottom: 12px;
}

.chat-item.user {
  justify-content: flex-end;
}

.chat-bubble {
  max-width: 88%;
  padding: 12px 14px;
  border-radius: 16px;
  white-space: pre-wrap;
  line-height: 1.65;
}

.chat-item.user .chat-bubble {
  background: #1f6feb;
  color: white;
}

.chat-item.assistant .chat-bubble {
  background: rgba(24, 34, 48, 0.06);
}

.tool-trace {
  margin-top: 18px;
  padding: 18px;
  border-radius: 18px;
  background: rgba(24, 34, 48, 0.04);
}

.tool-trace h3 {
  margin: 0 0 12px;
}

.trace-list {
  display: grid;
  gap: 10px;
}

.trace-item {
  padding: 12px 14px;
  border-radius: 14px;
  background: white;
}

.trace-item p {
  margin: 6px 0 0;
}

.chat-input {
  display: grid;
  gap: 12px;
  margin-top: 18px;
}

@media (max-width: 1180px) {
  .analysis-grid {
    grid-template-columns: 1fr;
  }

  .score-box {
    grid-template-columns: 1fr;
  }

  .report-grid {
    grid-template-columns: 1fr;
  }
}
</style>
