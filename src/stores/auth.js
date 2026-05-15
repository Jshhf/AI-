import { defineStore } from 'pinia'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('qiuzhi_token') || '',
    userId: Number(localStorage.getItem('qiuzhi_user_id') || 0),
    displayName: localStorage.getItem('qiuzhi_display_name') || '',
  }),
  actions: {
    setAuth(payload) {
      this.token = payload.token
      this.userId = payload.userId
      this.displayName = payload.displayName
      localStorage.setItem('qiuzhi_token', payload.token)
      localStorage.setItem('qiuzhi_user_id', String(payload.userId))
      localStorage.setItem('qiuzhi_display_name', payload.displayName)
    },
    logout() {
      this.token = ''
      this.userId = 0
      this.displayName = ''
      localStorage.removeItem('qiuzhi_token')
      localStorage.removeItem('qiuzhi_user_id')
      localStorage.removeItem('qiuzhi_display_name')
    },
  },
})
