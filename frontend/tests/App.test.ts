import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import App from '../src/App.vue'

describe('App', () => {
  it('renders the active route', () => {
    const wrapper = mount(App, {
      global: {
        stubs: {
          RouterView: { template: '<div>route content</div>' },
        },
      },
    })

    expect(wrapper.text()).toContain('route content')
  })
})

