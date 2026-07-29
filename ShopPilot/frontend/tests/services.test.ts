import type { AxiosResponse } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { http, type ApiEnvelope } from '../src/api/http'
import { afterSalesApi, authApi, orderApi } from '../src/api/services'
import type { OperationResult, OrderSummary, PageResult, TokenResult } from '../src/api/types'

function response<T>(data: T): AxiosResponse<ApiEnvelope<T>> {
  return {
    data: { success: true, code: 'OK', message: 'success', data, timestamp: '2026-07-19T00:00:00Z' },
    status: 200,
    statusText: 'OK',
    headers: {},
    config: { headers: {} } as AxiosResponse<ApiEnvelope<T>>['config'],
  }
}

describe('API services', () => {
  afterEach(() => vi.restoreAllMocks())

  it('uses the documented login endpoint and unwraps the response envelope', async () => {
    const token: TokenResult = {
      accessToken: 'access', tokenType: 'Bearer', expiresInSeconds: 900,
      refreshToken: 'refresh', refreshExpiresInSeconds: 2592000,
    }
    const post = vi.spyOn(http, 'post').mockResolvedValue(response(token))

    await expect(authApi.login('demo', 'secret')).resolves.toEqual(token)
    expect(post).toHaveBeenCalledWith('/api/v1/auth/login', { username: 'demo', password: 'secret' })
  })

  it('maps order filters to the documented current-user endpoint', async () => {
    const page: PageResult<OrderSummary> = { items: [], nextCursor: null, hasMore: false }
    const get = vi.spyOn(http, 'get').mockResolvedValue(response(page))

    await orderApi.list({ status: 'DELIVERED', pageSize: 20 })
    expect(get).toHaveBeenCalledWith('/api/v1/orders', { params: { status: 'DELIVERED', pageSize: 20 } })
  })

  it('adds an idempotency key when creating an after-sales preview', async () => {
    const operation: OperationResult = {
      operationId: 'op_1', operationType: 'CREATE_AFTER_SALES', status: 'WAITING_USER_CONFIRMATION',
      resourceVersion: 0, previewVersion: 1, summary: {},
    }
    const post = vi.spyOn(http, 'post').mockResolvedValue(response(operation))

    await afterSalesApi.preview({
      orderNo: 'ORD1', orderItemNo: 'OI1', type: 'RETURN_AND_REFUND', quantity: 1,
      reasonCode: 'QUALITY_ISSUE',
    })

    const call = post.mock.calls[0]
    expect(call?.[0]).toBe('/api/v1/after-sales/previews')
    expect(call?.[2]?.headers).toHaveProperty('Idempotency-Key')
  })
})
