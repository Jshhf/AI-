import axios from 'axios'
import { useAuthStore } from '../stores/auth'

const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

const shouldAttachToken = (config) => {
  const url = config?.url || ''
  return !url.includes('/auth/login')
}

const resetAuthIfUnauthorized = (error) => {
  const status = error?.response?.status
  if (status === 401 || status === 403) {
    const authStore = useAuthStore()
    authStore.logout()
    if (window.location.pathname !== '/login') {
      window.location.href = '/login'
    }
  }
}

http.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  if (authStore.token && shouldAttachToken(config)) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    resetAuthIfUnauthorized(error)
    const message = error?.response?.data?.message || error.message || '请求失败'
    return Promise.reject(new Error(message))
  },
)

export const previewClient = axios.create({
  baseURL: '/api',
  timeout: 15000,
  responseType: 'blob',
})

previewClient.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  if (authStore.token) {
    config.headers.Authorization = `Bearer ${authStore.token}`
  }
  return config
})

previewClient.interceptors.response.use(
  (response) => response,
  (error) => {
    resetAuthIfUnauthorized(error)
    return Promise.reject(error)
  },
)

export default http
