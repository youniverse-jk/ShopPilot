export interface PageResult<T> {
  items: T[]
  nextCursor: string | null
  hasMore: boolean
}

export interface TokenResult {
  accessToken: string
  tokenType: string
  expiresInSeconds: number
  refreshToken: string
  refreshExpiresInSeconds: number
}

export interface CurrentUser {
  username: string
  displayName: string
  roles: string[]
  status: string
}

export interface ProductSummary {
  productNo: string
  name: string
  categoryCode: string
  salePrice: string
  currency: string
  status: string
  thumbnailUrl?: string
}

export interface OrderSummary {
  orderNo: string
  status: string
  paymentStatus: string
  fulfillmentStatus: string
  totalAmount: string
  paidAmount: string
  itemCount: number
  createdAt: string
}

export interface OrderItem {
  orderItemNo: string
  productNo: string
  productName: string
  quantity: number
  unitPrice: string
  paidAmount: string
  afterSalesAvailableQuantity: number
}

export interface OrderDetail extends OrderSummary {
  currency: string
  goodsAmount: string
  discountAmount: string
  shippingAmount: string
  items: OrderItem[]
  shippingAddress?: { recipient: string; mobile: string; region: string; detail: string }
}

export interface ShipmentEvent {
  status: string
  description: string
  location: string
  occurredAt: string
}

export interface Shipment {
  shipmentNo: string
  carrierCode: string
  trackingNoMasked: string
  status: string
  estimatedDeliveryAt?: string
  orderItemNos: string[]
  events: ShipmentEvent[]
}

export interface LogisticsResult { orderNo: string; shipments: Shipment[] }

export interface EligibilityRequest {
  orderNo: string
  orderItemNo: string
  type: string
  quantity: number
  reasonCode: string
}

export interface EligibilityResult {
  eligible: boolean
  type: string
  availableQuantity: number
  policy?: { title: string; version: string; effectiveDate: string }
  constraints: string[]
  calculationRef?: string
}

export interface OperationResult {
  operationId: string
  operationType: string
  status: string
  resourceVersion: number
  previewVersion: number
  summary: Record<string, unknown>
  confirmationToken?: string | null
  confirmationChallengeRequired?: boolean
  approval?: { approvalNo: string; status: string } | null
  result?: Record<string, unknown> | null
  failure?: { code: string; message: string; retryable: boolean } | null
  allowedActions?: string[]
  expiresAt?: string
  updatedAt?: string
}

export interface PolicyCitation {
  documentTitle: string
  documentVersion: string
  effectiveDate: string
  section: string
  summary: string
}

export interface PolicySearchResult {
  answerable: boolean
  answer: string | null
  reasonCode?: string
  citations: PolicyCitation[]
}

export interface AgentMessage {
  messageId: string
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  createdAt: string
}

export interface AgentRun {
  runId: string
  sessionId: string
  status: string
  resourceVersion: number
  steps: Array<{ type: string; title?: string; status?: string; summary?: string }>
  assistantMessage: AgentMessage | null
  pendingOperation: OperationResult | null
  failure: { code: string; message: string } | null
  startedAt: string
  completedAt: string | null
  allowedActions?: string[]
}

export interface MetadataOption { code: string; label: string }
export interface AfterSalesMetadata {
  schemaVersion: number
  afterSalesTypes: Array<MetadataOption & { requiresReturn: boolean }>
  reasonCodes: Array<MetadataOption & { applicableTypes: string[]; descriptionRequired: boolean }>
}

export type UnknownRecord = Record<string, unknown>
