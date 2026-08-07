import axios, { AxiosError } from 'axios'

export const ACCESS_TOKEN_KEY = 'shoppilot.accessToken'
export const REFRESH_TOKEN_KEY = 'shoppilot.refreshToken'

export interface ApiEnvelope<T> {
  success: boolean
  code: string
  message: string
  data: T
  timestamp: string
  traceId?: string
}

export class ApiError extends Error {
  constructor(
    public readonly code: string,
    message: string,
    public readonly status?: number,
    public readonly traceId?: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '',
  timeout: 10_000,
  headers: {
    'Content-Type': 'application/json',
  },
})

http.interceptors.request.use((config) => {
  const accessToken = localStorage.getItem(ACCESS_TOKEN_KEY)
  if (accessToken) config.headers.Authorization = `Bearer ${accessToken}`
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiEnvelope<never>>) => {
    const envelope = error.response?.data
    return Promise.reject(new ApiError(
      envelope?.code ?? 'NETWORK_ERROR',
      envelope?.message ?? (error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '无法连接服务，请检查后端状态'),
      error.response?.status,
      envelope?.traceId,
    ))
  },
)

export const idempotencyKey = (scope: string) => `${scope}:${crypto.randomUUID()}`

export async function requestData<T>(request: Promise<{ data: ApiEnvelope<T> }>): Promise<T> {
  const response = await request
  return response.data.data
}
