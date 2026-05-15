import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'

vi.mock('element-plus', () => ({
  ElMessage: {
    success: vi.fn(),
    error: vi.fn(),
  },
}))

vi.mock('../../services/http.js', () => ({
  default: {
    post: vi.fn().mockResolvedValue({
      data: {
        token: 'token',
        userId: 1,
        displayName: '演示用户',
      },
    }),
  },
}))

describe('LoginView', () => {
  let router
  let LoginView

  beforeEach(async () => {
    vi.resetModules()
    setActivePinia(createPinia())
    localStorage.clear()
    LoginView = (await import('../LoginView.vue')).default
    router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/', redirect: '/login' },
        { path: '/login', component: LoginView },
        { path: '/workspace', component: { template: '<div>workspace</div>' } },
      ],
    })
  })

  it('login success redirects to workspace', async () => {
    const wrapper = mount(LoginView, {
      global: {
        plugins: [router],
        stubs: {
          'el-form': { template: '<form><slot /></form>' },
          'el-form-item': { template: '<div><slot /></div>' },
          'el-input': {
            props: ['modelValue'],
            emits: ['update:modelValue'],
            template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
          },
          'el-button': {
            template: '<button @click="$emit(\'click\')"><slot /></button>',
          },
        },
      },
    })
    await router.push('/login')
    await router.isReady()

    await wrapper.find('button').trigger('click')
    await flushPromises()
    await flushPromises()

    expect(router.currentRoute.value.fullPath).toBe('/workspace')
  })
})
