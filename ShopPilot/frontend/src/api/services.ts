import { http, idempotencyKey, requestData } from './http'
import type {
  AfterSalesMetadata, AgentMessage, AgentRun, CurrentUser, EligibilityRequest,
  EligibilityResult, LogisticsResult, OperationResult, OrderDetail, OrderSummary,
  PageResult, PolicySearchResult, ProductSummary, TokenResult, UnknownRecord,
} from './types'

const idem = (scope: string) => ({ 'Idempotency-Key': idempotencyKey(scope) })

export const authApi = {
  login: (username: string, password: string) => requestData<TokenResult>(
    http.post('/api/v1/auth/login', { username, password }),
  ),
  refresh: (refreshToken: string) => requestData<TokenResult>(
    http.post('/api/v1/auth/token/refresh', { refreshToken }, { headers: idem('auth.refresh') }),
  ),
  logout: (refreshToken: string) => requestData<void>(
    http.post('/api/v1/auth/logout', { refreshToken }, { headers: idem('auth.logout') }),
  ),
  me: () => requestData<CurrentUser>(http.get('/api/v1/users/me')),
}

export const catalogApi = {
  afterSalesMetadata: () => requestData<AfterSalesMetadata>(http.get('/api/v1/metadata/after-sales')),
  ticketMetadata: () => requestData<UnknownRecord>(http.get('/api/v1/metadata/tickets')),
  products: (params?: { categoryCode?: string; pageSize?: number; cursor?: string }) =>
    requestData<PageResult<ProductSummary>>(http.get('/api/v1/products', { params })),
  product: (productNo: string) => requestData<UnknownRecord>(http.get(`/api/v1/products/${productNo}`)),
}

export const orderApi = {
  list: (params?: { status?: string; pageSize?: number; cursor?: string }) =>
    requestData<PageResult<OrderSummary>>(http.get('/api/v1/orders', { params })),
  detail: (orderNo: string) => requestData<OrderDetail>(http.get(`/api/v1/orders/${orderNo}`)),
  logistics: (orderNo: string) => requestData<LogisticsResult>(http.get(`/api/v1/orders/${orderNo}/logistics`)),
}

export const afterSalesApi = {
  eligibility: (body: EligibilityRequest) => requestData<EligibilityResult>(
    http.post('/api/v1/after-sales/eligibility-checks', body),
  ),
  preview: (body: EligibilityRequest & { calculationRef?: string }) => requestData<OperationResult>(
    http.post('/api/v1/after-sales/previews', body, { headers: idem('after-sales.preview') }),
  ),
  list: (params?: UnknownRecord) => requestData<PageResult<UnknownRecord>>(
    http.get('/api/v1/after-sales/requests', { params }),
  ),
  detail: (afterSalesNo: string) => requestData<UnknownRecord>(
    http.get(`/api/v1/after-sales/requests/${afterSalesNo}`),
  ),
}

export const operationApi = {
  detail: (operationId: string) => requestData<OperationResult>(http.get(`/api/v1/operations/${operationId}`)),
  challenge: (operationId: string, previewVersion: number, expectedVersion: number) =>
    requestData<OperationResult>(http.post(
      `/api/v1/operations/${operationId}/confirmation-challenges`,
      { previewVersion, expectedVersion }, { headers: idem('operation.challenge') },
    )),
  confirm: (operation: OperationResult, confirmationToken: string) => requestData<OperationResult>(http.post(
    `/api/v1/operations/${operation.operationId}/confirm`,
    { previewVersion: operation.previewVersion, expectedVersion: operation.resourceVersion, confirmationToken },
    { headers: idem('operation.confirm') },
  )),
  cancel: (operation: OperationResult) => requestData<OperationResult>(http.post(
    `/api/v1/operations/${operation.operationId}/cancel`,
    { expectedVersion: operation.resourceVersion, reasonCode: 'USER_CANCELLED' },
    { headers: idem('operation.cancel') },
  )),
}

export const ticketApi = {
  preview: (body: { type: string; orderNo: string; subject: string; description: string }) =>
    requestData<OperationResult>(http.post('/api/v1/tickets/previews', body, { headers: idem('ticket.preview') })),
  list: (params?: UnknownRecord) => requestData<PageResult<UnknownRecord>>(http.get('/api/v1/tickets', { params })),
  detail: (ticketNo: string) => requestData<UnknownRecord>(http.get(`/api/v1/tickets/${ticketNo}`)),
}

export const approvalApi = {
  list: (params?: UnknownRecord) => requestData<PageResult<UnknownRecord>>(http.get('/api/v1/admin/approvals', { params })),
  detail: (approvalNo: string) => requestData<UnknownRecord>(http.get(`/api/v1/admin/approvals/${approvalNo}`)),
  decide: (approvalNo: string, decision: string, reason: string, expectedVersion: number) =>
    requestData<UnknownRecord>(http.post(
      `/api/v1/admin/approvals/${approvalNo}/decisions`,
      { decision, reason, expectedVersion }, { headers: idem('approval.decision') },
    )),
}

export const knowledgeApi = {
  search: (body: { query: string; categoryCode?: string; policyType?: string; asOfDate?: string; maxCitations?: number }) =>
    requestData<PolicySearchResult>(http.post('/api/v1/policy-searches', body)),
  documents: (params?: UnknownRecord) => requestData<PageResult<UnknownRecord>>(
    http.get('/api/v1/admin/knowledge/documents', { params }),
  ),
  document: (documentNo: string) => requestData<UnknownRecord>(http.get(`/api/v1/admin/knowledge/documents/${documentNo}`)),
  createDocument: (body: UnknownRecord) => requestData<UnknownRecord>(http.post(
    '/api/v1/admin/knowledge/documents', body, { headers: idem('knowledge.create') },
  )),
  publish: (documentNo: string, expectedVersion: number) => requestData<UnknownRecord>(http.post(
    `/api/v1/admin/knowledge/documents/${documentNo}/publish`, { expectedVersion }, { headers: idem('knowledge.publish') },
  )),
  deactivate: (documentNo: string, expectedVersion: number) => requestData<UnknownRecord>(http.post(
    `/api/v1/admin/knowledge/documents/${documentNo}/deactivate`, { expectedVersion }, { headers: idem('knowledge.deactivate') },
  )),
  job: (jobId: string) => requestData<UnknownRecord>(http.get(`/api/v1/admin/knowledge/jobs/${jobId}`)),
}

export const agentApi = {
  createSession: () => requestData<{ sessionId: string; status: string; resourceVersion: number }>(http.post(
    '/api/v1/agent/sessions', { channel: 'WEB' }, { headers: idem('agent.session') },
  )),
  messages: (sessionId: string, params?: { pageSize?: number; cursor?: string }) =>
    requestData<PageResult<AgentMessage>>(http.get(`/api/v1/agent/sessions/${sessionId}/messages`, { params })),
  sendMessage: (sessionId: string, content: string) => requestData<{ runId: string; status: string }>(http.post(
    `/api/v1/agent/sessions/${sessionId}/messages`, { content }, { headers: idem('agent.message') },
  )),
  run: (runId: string) => requestData<AgentRun>(http.get(`/api/v1/agent/runs/${runId}`)),
  cancelRun: (runId: string, expectedVersion: number) => requestData<AgentRun>(http.post(
    `/api/v1/agent/runs/${runId}/cancel`, { expectedVersion }, { headers: idem('agent.cancel') },
  )),
}
