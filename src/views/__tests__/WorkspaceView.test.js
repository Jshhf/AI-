import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

vi.mock('element-plus', () => ({
  ElMessage: {
    warning: vi.fn(),
    success: vi.fn(),
    error: vi.fn(),
  },
}))

vi.mock('../../services/http.js', () => ({
  default: {
    post: vi.fn(),
    get: vi.fn(),
  },
  previewClient: {
    get: vi.fn(),
  },
}))

describe('WorkspaceView', () => {
  let router
  let WorkspaceView

  beforeEach(async () => {
    vi.resetModules()
    setActivePinia(createPinia())
    WorkspaceView = (await import('../WorkspaceView.vue')).default
    const store = useAuthStore()
    store.setAuth({ token: 'token', userId: 1, displayName: '演示用户' })
    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', redirect: '/workspace' },
        { path: '/workspace', component: WorkspaceView },
        { path: '/analysis/:id', component: { template: '<div>analysis</div>' } },
      ],
    })
  })

  it('shows preview container', () => {
    const wrapper = mount(WorkspaceView, {
      global: {
        plugins: [router],
        stubs: {
          'el-upload': { template: '<div><slot /></div>' },
          'el-button': { template: '<button><slot /></button>' },
          'el-form': { template: '<form><slot /></form>' },
          'el-form-item': { template: '<div><slot /></div>' },
          'el-input': { template: '<input />' },
        },
      },
    })

    expect(wrapper.text()).toContain('PDF 预览')
    expect(wrapper.text()).toContain('上传成功后在这里预览简历内容')
  })
})
