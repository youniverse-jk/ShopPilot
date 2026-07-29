import { computed, reactive } from 'vue'
import { ACCESS_TOKEN_KEY, REFRESH_TOKEN_KEY } from '../api/http'
import { authApi } from '../api/services'
import type { CurrentUser } from '../api/types'

const state = reactive<{ user: CurrentUser | null; ready: boolean }>({ user: null, ready: false })

export function useSession() {
  const authenticated = computed(() => Boolean(localStorage.getItem(ACCESS_TOKEN_KEY)))

  const applyTokens = (accessToken: string, refreshToken: string) => {
    localStorage.setItem(ACCESS_TOKEN_KEY, accessToken)
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken)
  }

  const clear = () => {
    localStorage.removeItem(ACCESS_TOKEN_KEY)
    localStorage.removeItem(REFRESH_TOKEN_KEY)
    state.user = null
  }

  const loadUser = async () => {
    if (!authenticated.value) {
      state.ready = true
      return
    }
    try {
      state.user = await authApi.me()
    } finally {
      state.ready = true
    }
  }

  return { state, authenticated, applyTokens, clear, loadUser }
}
