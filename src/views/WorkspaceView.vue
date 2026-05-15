<script setup>
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http, { previewClient } from '../services/http'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const uploadLoading = ref(false)
const jdLoading = ref(false)
const resumeInfo = ref(null)
const jobInfo = ref(null)
const uploadFile = ref(null)
const previewBlobUrl = ref('')

const jdForm = reactive({
  title: 'Java 后端开发实习生',
  company: '示例科技',
  jdText: `岗位职责：
1. 参与 Java 后端接口开发与联调；
2. 负责 Spring Boot、MySQL、Redis 相关功能实现；
3. 协助完成接口设计、日志排查与性能优化。

岗位要求：
1. 熟悉 Java、Spring Boot、MySQL、Redis、Git；
2. 了解 SQL、HTTP、JVM、数据结构；
3. 有项目经验者优先。`,
})

const previewUrl = computed(() => {
  return previewBlobUrl.value
})

const handleChoose = (file) => {
  uploadFile.value = file?.raw || null
}

const submitResume = async () => {
  if (!uploadFile.value) {
    ElMessage.warning('请先选择 PDF 简历')
    return
  }
  uploadLoading.value = true
  try {
    const formData = new FormData()
    formData.append('file', uploadFile.value)
    const res = await http.post('/resumes/upload', formData)
    const detail = await http.get(`/resumes/${res.data.resumeId}`)
    resumeInfo.value = detail.data
    await loadPreview(detail.data.resumeId)
    ElMessage.success('简历上传并解析成功')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    uploadLoading.value = false
  }
}

const submitAnalysis = async () => {
  if (!resumeInfo.value?.resumeId) {
    ElMessage.warning('请先上传并解析简历')
    return
  }
  jdLoading.value = true
  try {
    const jobRes = await http.post('/jobs', jdForm)
    jobInfo.value = jobRes.data
    const analysisRes = await http.post('/analysis/run', {
      resumeId: resumeInfo.value.resumeId,
      jobId: jobInfo.value.jobId,
    })
    ElMessage.success('分析报告已生成')
    router.push(`/analysis/${analysisRes.data.analysisId}`)
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    jdLoading.value = false
  }
}

const logout = () => {
  authStore.logout()
  router.push('/login')
}

const loadPreview = async (resumeId) => {
  if (previewBlobUrl.value) {
    URL.revokeObjectURL(previewBlobUrl.value)
    previewBlobUrl.value = ''
  }
  const response = await previewClient.get(`/resumes/${resumeId}/preview`)
  previewBlobUrl.value = URL.createObjectURL(response.data)
}

onBeforeUnmount(() => {
  if (previewBlobUrl.value) {
    URL.revokeObjectURL(previewBlobUrl.value)
  }
})
</script>

<template>
  <div class="page-shell workspace-page">
    <header class="workspace-header">
      <div>
        <p class="muted">欢迎回来，{{ authStore.displayName }}</p>
        <h1>求职工作台</h1>
      </div>
      <div class="header-actions">
        <span class="muted">演示模式</span>
        <el-button plain @click="logout">退出登录</el-button>
      </div>
    </header>

    <section class="workspace-grid">
      <div class="glass-card panel">
        <h2 class="section-title">1. 上传 PDF 简历</h2>
        <p class="muted">仅支持文本型 PDF。上传后会自动提取教育、技能、项目等结构化内容。</p>
        <el-upload
          :auto-upload="false"
          :show-file-list="false"
          accept=".pdf,application/pdf"
          :on-change="handleChoose"
        >
          <el-button type="primary" plain>选择简历文件</el-button>
        </el-upload>
        <p class="muted file-hint">{{ uploadFile?.name || '暂未选择文件' }}</p>
        <el-button type="primary" :loading="uploadLoading" @click="submitResume">上传并解析</el-button>

        <div v-if="resumeInfo" class="resume-summary">
          <h3>结构化摘要</h3>
          <p><strong>姓名：</strong>{{ resumeInfo.basicInfo?.name || '未识别' }}</p>
          <p><strong>技能：</strong>{{ resumeInfo.skills?.slice(0, 8).join('、') || '暂无' }}</p>
          <p><strong>项目数：</strong>{{ resumeInfo.projects?.length || 0 }}</p>
          <p class="muted">{{ resumeInfo.rawTextPreview }}</p>
        </div>
      </div>

      <div class="glass-card panel preview-panel">
        <h2 class="section-title">2. PDF 预览</h2>
        <div class="preview-box">
          <iframe v-if="previewUrl" :src="previewUrl" title="PDF 预览" />
          <div v-else class="empty-state">上传成功后在这里预览简历内容</div>
        </div>
      </div>

      <div class="glass-card panel">
        <h2 class="section-title">3. 填写岗位 JD</h2>
        <el-form label-position="top">
          <el-form-item label="岗位名称">
            <el-input v-model="jdForm.title" />
          </el-form-item>
          <el-form-item label="公司名称">
            <el-input v-model="jdForm.company" />
          </el-form-item>
          <el-form-item label="职位描述">
            <el-input v-model="jdForm.jdText" type="textarea" :rows="16" />
          </el-form-item>
          <el-button type="primary" :loading="jdLoading" @click="submitAnalysis">生成分析报告</el-button>
        </el-form>
      </div>
    </section>
  </div>
</template>

<style scoped>
.workspace-page {
  max-width: 1440px;
  margin: 0 auto;
}

.workspace-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.workspace-header h1 {
  margin: 8px 0 0;
  font-size: 36px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.workspace-grid {
  display: grid;
  grid-template-columns: 1fr 1.2fr 1fr;
  gap: 20px;
  align-items: start;
}

.panel {
  padding: 22px;
}

.file-hint {
  min-height: 22px;
}

.resume-summary {
  margin-top: 20px;
  padding: 18px;
  border-radius: 18px;
  background: rgba(31, 111, 235, 0.05);
}

.resume-summary h3 {
  margin: 0 0 12px;
}

.preview-panel {
  min-height: 720px;
}

.preview-box {
  overflow: hidden;
  min-height: 640px;
  border-radius: 18px;
  background: #f3f5fa;
}

.preview-box iframe {
  width: 100%;
  height: 640px;
  border: none;
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 640px;
  color: #6b778c;
}

@media (max-width: 1180px) {
  .workspace-grid {
    grid-template-columns: 1fr;
  }
}
</style>
