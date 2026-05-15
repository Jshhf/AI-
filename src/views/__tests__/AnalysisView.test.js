import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth'

vi.mock('echarts', () => ({
  init: () => ({
    setOption: vi.fn(),
  }),
}))

vi.mock('element-plus', () => ({
  ElMessage: {
    error: vi.fn(),
  },
}))

vi.mock('../../services/http.js', () => ({
  default: {
    get: vi
      .fn()
      .mockResolvedValueOnce({
        data: {
          analysisId: 1,
          score: 78,
          summary: '匹配度较好',
          keywordMatches: ['Java', 'Spring Boot'],
          gaps: ['Redis'],
          highlights: ['项目经历可重点突出：求职系统'],
          risks: ['缺少 Redis 项目细节'],
          suggestions: ['补强 Redis'],
          projectRewriteSuggestion: '改写建议',
          selfIntroSuggestion: '自我介绍建议',
        },
      })
      .mockResolvedValueOnce({ data: [] }),
  },
}))

describe('AnalysisView', () => {
  let router
  let AnalysisView

  beforeEach(async () => {
    vi.resetModules()
    setActivePinia(createPinia())
    AnalysisView = (await import('../AnalysisView.vue')).default
    const store = useAuthStore()
    store.setAuth({ token: 'token', userId: 1, displayName: '演示用户' })
    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', redirect: '/analysis/1' },
        { path: '/analysis/:id', component: AnalysisView },
        { path: '/workspace', component: { template: '<div>workspace</div>' } },
      ],
    })
  })

  it('renders report cards', async () => {
    const wrapper = mount(AnalysisView, {
      global: {
        plugins: [router],
        directives: {
          loading: {},
        },
        stubs: {
          'el-button': { template: '<button @click="$emit(\'click\')"><slot /></button>' },
          'el-input': { template: '<textarea />' },
          'el-textarea': { template: '<textarea />' },
        },
      },
    })
    await router.push('/analysis/1')
    await router.isReady()

    await flushPromises()
    await flushPromises()
    await flushPromises()

    expect(wrapper.text()).toContain('综合匹配度')
    expect(wrapper.text()).toContain('工具轨迹')
    expect(wrapper.text()).toContain('项目改写建议')
  })
})
