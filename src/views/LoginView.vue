<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../services/http'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const loading = ref(false)
const form = reactive({
  username: 'demo',
  password: '123456',
})

const handleLogin = async () => {
  loading.value = true
  try {
    const res = await http.post('/auth/login', form)
    authStore.setAuth(res.data)
    ElMessage.success('登录成功')
    router.push('/workspace')
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page-shell login-page">
    <div class="login-hero">
      <div class="glass-card hero-panel">
        <div class="hero-copy">
          <p class="eyebrow">AI Agent 全栈作品</p>
          <h1>AI 求职辅导助手</h1>
          <p class="muted">
            帮你上传简历、解析 JD、生成岗位匹配报告，并通过 Agent 继续追问项目改写、面试问题和自我介绍。
          </p>
          <div class="hero-tags">
            <span>简历解析</span>
            <span>岗位匹配</span>
            <span>Agent 追问</span>
            <span>工具轨迹</span>
          </div>
        </div>
        <div class="glass-card form-panel">
          <h2>登录演示环境</h2>
          <p class="muted">演示账号：demo / 123456</p>
          <el-form label-position="top">
            <el-form-item label="用户名">
              <el-input v-model="form.username" placeholder="请输入用户名" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
            </el-form-item>
            <el-button type="primary" class="submit-btn" :loading="loading" @click="handleLogin">
              进入工作台
            </el-button>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-hero {
  width: min(1180px, 100%);
}

.hero-panel {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 24px;
  padding: 32px;
}

.hero-copy h1 {
  margin: 10px 0 16px;
  font-size: 52px;
  line-height: 1.02;
}

.eyebrow {
  display: inline-flex;
  margin: 0;
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(31, 111, 235, 0.1);
  color: #1f6feb;
  font-weight: 700;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 28px;
}

.hero-tags span {
  padding: 10px 14px;
  border-radius: 14px;
  background: rgba(24, 34, 48, 0.05);
  font-weight: 600;
}

.form-panel {
  padding: 28px;
}

.form-panel h2 {
  margin: 0 0 8px;
  font-size: 28px;
}

.submit-btn {
  width: 100%;
  height: 46px;
  margin-top: 8px;
}

@media (max-width: 900px) {
  .hero-panel {
    grid-template-columns: 1fr;
  }

  .hero-copy h1 {
    font-size: 38px;
  }
}
</style>
