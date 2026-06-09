<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { AddIcon, DeleteIcon } from 'tdesign-icons-vue-next'
import { createOrderApi, updateOrderApi } from '@/api/orders'
import { listProductsApi } from '@/api/products'
import { listCustomerAddresses, listCustomers } from '@/api/customers'
import type {
  CustomerAddress,
  CustomerRecord,
  OrderItemRecord,
  OrderRecord,
  Product,
} from '@/api/types'
import { ApiBusinessError } from '@/api/types'
import { formatMoney } from '@/utils/format'

type ItemRow = {
  key: number
  productId?: number
  quantity: number
  discount: number
  productError: string
  quantityError: string
  discountError: string
}

const props = defineProps<{
  visible: boolean
  mode: 'create' | 'edit'
  order?: OrderRecord | null
}>()

const emit = defineEmits<{
  'update:visible': [visible: boolean]
  saved: []
}>()

const dialogVisible = computed({
  get: () => props.visible,
  set: (value: boolean) => emit('update:visible', value),
})

const products = ref<Product[]>([])
const customers = ref<CustomerRecord[]>([])
const addresses = ref<CustomerAddress[]>([])
const productsLoading = ref(false)
const customersLoading = ref(false)
const addressesLoading = ref(false)
const submitting = ref(false)
const itemRows = ref<ItemRow[]>([])
let itemRowSeed = 0

const fieldError = reactive({
  items: '',
  customerId: '',
  customerAddressId: '',
  address: '',
})

const form = reactive<{
  customerId?: number
  customerAddressId?: number
  orderDiscountAmount: number
  address: string
}>({
  customerId: undefined,
  customerAddressId: undefined,
  orderDiscountAmount: 0,
  address: '',
})

const isEdit = computed(() => props.mode === 'edit')
const selectedAddress = computed(() =>
  addresses.value.find((item) => item.id === form.customerAddressId)
)

const productOptions = computed(() => {
  const productMap = new Map<number, Product>()
  products.value.forEach((product) => productMap.set(product.id, product))

  if (props.order) {
    getOrderItemSnapshots(props.order).forEach((item) => {
      if (!productMap.has(item.productId)) {
        productMap.set(item.productId, {
          id: item.productId,
          name: item.productNameSnapshot || item.productName,
          productNo: item.productNoSnapshot,
          spec: item.productSpecSnapshot,
          unit: item.productUnitSnapshot,
          price: Number(item.unitPrice || 0),
          stock: 0,
        })
      }
    })
  }

  return Array.from(productMap.values())
})

const totalQuantity = computed(() =>
  itemRows.value.reduce((sum, row) => sum + Number(row.quantity || 0), 0)
)
const originalAmount = computed(() =>
  itemRows.value.reduce((sum, row) => sum + getRowOriginalAmount(row), 0)
)
const discountedAmount = computed(() =>
  itemRows.value.reduce((sum, row) => sum + getRowDiscountedAmount(row), 0)
)
const productDiscountAmount = computed(() =>
  Math.max(originalAmount.value - discountedAmount.value, 0)
)
const orderDiscountAmount = computed(() => Number(form.orderDiscountAmount || 0))
const totalAmount = computed(() => Math.max(discountedAmount.value - orderDiscountAmount.value, 0))

function getOrderItemSnapshots(order: OrderRecord): OrderItemRecord[] {
  if (order.items?.length) {
    return order.items
  }

  return [
    {
      productId: order.productId,
      productName: order.productName,
      productNoSnapshot: order.productNoSnapshot,
      productNameSnapshot: order.productNameSnapshot,
      productSpecSnapshot: order.productSpecSnapshot,
      productUnitSnapshot: order.productUnitSnapshot,
      unitPrice: order.unitPrice,
      quantity: order.quantity,
      discount: order.items?.[0]?.discount ?? 1,
      originalAmount: order.originalAmount ?? order.totalAmount,
      productDiscountAmount: order.productDiscountAmount ?? 0,
      orderDiscountAmount: order.orderDiscountAmount ?? 0,
      lineAmount: order.totalAmount,
      shippedQuantity: 0,
      returnedQuantity: 0,
    },
  ]
}

function createItemRow(productId?: number, quantity = 1, discount = 1): ItemRow {
  itemRowSeed += 1
  return {
    key: itemRowSeed,
    productId,
    quantity,
    discount,
    productError: '',
    quantityError: '',
    discountError: '',
  }
}

function getProduct(productId?: number) {
  if (!productId) {
    return undefined
  }
  return productOptions.value.find((item) => item.id === productId)
}

function productAllowsDiscount(productId?: number) {
  const product = getProduct(productId)
  return product?.discountAllowed !== false
}

function updateRowDefaultDiscount(row: ItemRow) {
  row.discount = productAllowsDiscount(row.productId)
    ? Number(getProduct(row.productId)?.defaultDiscount ?? 1)
    : 1
}

function getRowOriginalAmount(row: ItemRow) {
  const product = getProduct(row.productId)
  return Number(product?.price || 0) * Number(row.quantity || 0)
}

function getRowDiscountedAmount(row: ItemRow) {
  return getRowOriginalAmount(row) * Number(row.discount || 0)
}

function addItemRow() {
  itemRows.value.push(createItemRow())
}

function removeItemRow(key: number) {
  if (itemRows.value.length <= 1) {
    itemRows.value = [createItemRow()]
    return
  }
  itemRows.value = itemRows.value.filter((row) => row.key !== key)
}

async function ensureProducts() {
  if (products.value.length || productsLoading.value) {
    return
  }

  productsLoading.value = true
  try {
    products.value = await listProductsApi()
  } catch (error) {
    const message = error instanceof Error ? error.message : '产品列表加载失败'
    MessagePlugin.error(message)
  } finally {
    productsLoading.value = false
  }
}

async function ensureCustomers() {
  if (customers.value.length || customersLoading.value) {
    return
  }

  customersLoading.value = true
  try {
    const data = await listCustomers({ page: 1, size: 100, status: 'ACTIVE' })
    customers.value = data.records
  } catch (error) {
    const message = error instanceof Error ? error.message : '客户列表加载失败'
    MessagePlugin.error(message)
  } finally {
    customersLoading.value = false
  }
}

async function loadAddresses(customerId?: number) {
  addresses.value = []
  form.customerAddressId = undefined
  if (!customerId) {
    return
  }

  addressesLoading.value = true
  try {
    addresses.value = await listCustomerAddresses(customerId)
    const defaultAddress = addresses.value.find((item) => item.defaultFlag)
    form.customerAddressId = defaultAddress?.id || addresses.value[0]?.id
  } catch (error) {
    const message = error instanceof Error ? error.message : '客户地址加载失败'
    MessagePlugin.error(message)
  } finally {
    addressesLoading.value = false
  }
}

function clearErrors() {
  fieldError.items = ''
  fieldError.customerId = ''
  fieldError.customerAddressId = ''
  fieldError.address = ''
  itemRows.value.forEach((row) => {
    row.productError = ''
    row.quantityError = ''
    row.discountError = ''
  })
}

function resetForm() {
  clearErrors()

  if (isEdit.value && props.order) {
    form.customerId = props.order.customerId
    form.customerAddressId = props.order.customerAddressId
    form.orderDiscountAmount = Number(props.order.orderDiscountAmount ?? 0)
    form.address = props.order.address || ''
    itemRows.value = getOrderItemSnapshots(props.order).map((item) =>
      createItemRow(item.productId, item.quantity, Number(item.discount ?? 1))
    )
    return
  }

  form.customerId = undefined
  form.customerAddressId = undefined
  form.orderDiscountAmount = 0
  form.address = ''
  itemRows.value = [createItemRow()]
}

function validateForm() {
  clearErrors()

  if (!itemRows.value.length) {
    fieldError.items = '请至少添加一条商品明细'
  }

  const selectedProductIds = new Set<number>()
  itemRows.value.forEach((row) => {
    if (!row.productId) {
      row.productError = '请选择产品'
    } else if (selectedProductIds.has(row.productId)) {
      row.productError = '商品不能重复选择'
    } else {
      selectedProductIds.add(row.productId)
    }
    if (!Number.isInteger(Number(row.quantity)) || Number(row.quantity) < 1) {
      row.quantityError = '数量必须为大于 0 的整数'
    }
    if (Number(row.discount) < 0 || Number(row.discount) > 1) {
      row.discountError = '折扣必须在 0 到 1 之间'
    }
    if (!productAllowsDiscount(row.productId) && Number(row.discount) !== 1) {
      row.discountError = '该商品不允许优惠'
    }
  })

  if (Number(form.orderDiscountAmount) < 0) {
    fieldError.items = '订单优惠金额不能小于 0'
  }

  const eligibleAmount = itemRows.value
    .filter((row) => productAllowsDiscount(row.productId))
    .reduce((sum, row) => sum + getRowDiscountedAmount(row), 0)
  if (Number(form.orderDiscountAmount) > 0 && eligibleAmount <= 0) {
    fieldError.items = '订单中不存在可优惠商品，不能设置订单优惠'
  } else if (Number(form.orderDiscountAmount) > eligibleAmount) {
    fieldError.items = '订单优惠金额不能超过可优惠商品折扣后金额'
  }

  if (!isEdit.value && !form.customerId) {
    fieldError.customerId = '请选择客户'
  }

  if (form.customerId && !form.customerAddressId) {
    fieldError.customerAddressId = '请选择客户地址'
  }

  if (form.address.length > 255) {
    fieldError.address = '收货地址/备注最多 255 个字符'
  }

  const rowValid = itemRows.value.every(
    (row) => !row.productError && !row.quantityError && !row.discountError
  )
  return (
    rowValid &&
    !fieldError.items &&
    !fieldError.customerId &&
    !fieldError.customerAddressId &&
    !fieldError.address
  )
}

function buildItemPayload() {
  return itemRows.value
    .filter((row) => row.productId)
    .map((row) => ({
      productId: Number(row.productId),
      quantity: Number(row.quantity),
      discount: Number(row.discount),
    }))
}

async function submitOrder() {
  if (!validateForm()) {
    return
  }

  submitting.value = true

  try {
    const payload = {
      items: buildItemPayload(),
      customerId: form.customerId,
      customerAddressId: form.customerAddressId,
      orderDiscountAmount: Number(form.orderDiscountAmount ?? 0),
      address: form.address.trim(),
    }

    if (isEdit.value && props.order) {
      await updateOrderApi(props.order.id, payload)
      MessagePlugin.success('订单修改成功')
    } else {
      await createOrderApi(payload)
      MessagePlugin.success('订单创建成功')
    }

    emit('saved')
    dialogVisible.value = false
  } catch (error) {
    if (error instanceof ApiBusinessError && error.code === 400) {
      fieldError.items = error.message
    } else if (error instanceof ApiBusinessError && [403, 404, 409].includes(error.code)) {
      MessagePlugin.warning(error.message)
    } else {
      const message = error instanceof Error ? error.message : '订单保存失败'
      MessagePlugin.error(message)
    }
  } finally {
    submitting.value = false
  }
}

watch(
  () => props.visible,
  async (visible) => {
    if (!visible) {
      return
    }

    resetForm()
    await ensureProducts()
    await ensureCustomers()
    if (form.customerId) {
      await loadAddresses(form.customerId)
      if (props.order?.customerAddressId) {
        form.customerAddressId = props.order.customerAddressId
      }
    }
  }
)

watch(
  () => form.customerId,
  async (customerId, oldCustomerId) => {
    if (!dialogVisible.value || customerId === oldCustomerId) return
    await loadAddresses(customerId)
  }
)
</script>

<template>
  <t-dialog
    v-model:visible="dialogVisible"
    attach="body"
    :header="isEdit ? '编辑订单' : '新增订单'"
    width="min(760px, calc(100vw - 32px))"
    :footer="false"
    destroy-on-close
  >
    <form class="order-form" @submit.prevent="submitOrder">
      <div class="form-field">
        <div class="field-heading">
          <span class="field-label">商品明细</span>
          <t-button variant="text" size="small" @click="addItemRow">
            <template #icon>
              <AddIcon />
            </template>
            添加
          </t-button>
        </div>

        <div class="item-rows" :aria-busy="productsLoading">
          <div v-for="row in itemRows" :key="row.key" class="item-row">
            <label class="item-field" :for="`order-product-${row.key}`">
              <span>产品</span>
              <t-select
                :id="`order-product-${row.key}`"
                v-model="row.productId"
                @change="updateRowDefaultDiscount(row)"
                :loading="productsLoading"
                placeholder="请选择产品"
                :popup-props="{ overlayClassName: 'oms-product-select-popup' }"
                clearable
                filterable
              >
                <t-option
                  v-for="product in productOptions"
                  :key="product.id"
                  :value="product.id"
                  :label="product.name"
                >
                  <div class="product-option">
                    <span>{{ product.name }}</span>
                    <small>{{
                      [product.productNo, product.spec, product.unit].filter(Boolean).join(' / ') ||
                      '未配置规格'
                    }}</small>
                    <small>
                      {{ formatMoney(product.price) }} / 库存 {{ product.stock }}
                      {{ product.discountAllowed === false ? ' / 禁止优惠' : '' }}
                    </small>
                  </div>
                </t-option>
              </t-select>
              <small v-if="row.productError" class="field-error">{{ row.productError }}</small>
            </label>

            <label class="item-field" :for="`order-quantity-${row.key}`">
              <span>数量</span>
              <t-input-number
                :id="`order-quantity-${row.key}`"
                v-model="row.quantity"
                :min="1"
                :decimal-places="0"
                theme="row"
                align="center"
              />
              <small v-if="row.quantityError" class="field-error">{{ row.quantityError }}</small>
            </label>

            <label class="item-field" :for="`order-discount-${row.key}`">
              <span>折扣</span>
              <t-input-number
                :id="`order-discount-${row.key}`"
                v-model="row.discount"
                :min="0"
                :max="1"
                :step="0.01"
                :decimal-places="2"
                theme="row"
                align="center"
                :disabled="!productAllowsDiscount(row.productId)"
              />
              <small v-if="row.discountError" class="field-error">{{ row.discountError }}</small>
            </label>

            <div class="item-amount">
              <span>小计</span>
              <strong class="money-text">{{ formatMoney(getRowDiscountedAmount(row)) }}</strong>
              <small v-if="!productAllowsDiscount(row.productId)">不可优惠</small>
            </div>

            <t-button
              class="item-remove"
              shape="square"
              variant="outline"
              theme="danger"
              :disabled="itemRows.length <= 1"
              :aria-label="`删除第 ${itemRows.findIndex((item) => item.key === row.key) + 1} 条明细`"
              @click="removeItemRow(row.key)"
            >
              <template #icon>
                <DeleteIcon />
              </template>
            </t-button>
          </div>
        </div>
        <p v-if="fieldError.items" class="field-error">{{ fieldError.items }}</p>
      </div>

      <div class="form-field">
        <label class="field-label" for="order-discount-amount">订单优惠</label>
        <t-input-number
          id="order-discount-amount"
          v-model="form.orderDiscountAmount"
          :min="0"
          :decimal-places="2"
          theme="row"
          align="left"
        />
      </div>

      <div class="form-field">
        <label class="field-label" for="order-customer">客户</label>
        <t-select
          id="order-customer"
          v-model="form.customerId"
          :loading="customersLoading"
          placeholder="请选择客户"
          filterable
        >
          <t-option
            v-for="customer in customers"
            :key="customer.id"
            :value="customer.id"
            :label="customer.name"
          >
            <div class="product-option">
              <span>{{ customer.name }}</span>
              <small>{{ customer.contactName }} / {{ customer.contactPhone }}</small>
            </div>
          </t-option>
        </t-select>
        <p v-if="fieldError.customerId" class="field-error">{{ fieldError.customerId }}</p>
      </div>

      <div class="form-field">
        <label class="field-label" for="order-address-select">客户地址</label>
        <t-select
          id="order-address-select"
          v-model="form.customerAddressId"
          :disabled="!form.customerId"
          :loading="addressesLoading"
          placeholder="请选择客户地址"
          clearable
          filterable
        >
          <t-option
            v-for="address in addresses"
            :key="address.id"
            :value="address.id"
            :label="address.detailAddress"
          >
            <div class="product-option">
              <span>{{ address.receiverName }} / {{ address.receiverPhone }}</span>
              <small>{{
                [address.province, address.city, address.district, address.detailAddress]
                  .filter(Boolean)
                  .join(' ')
              }}</small>
            </div>
          </t-option>
        </t-select>
        <p v-if="fieldError.customerAddressId" class="field-error">
          {{ fieldError.customerAddressId }}
        </p>
      </div>

      <div class="form-field">
        <span class="field-label">金额</span>
        <div class="amount-preview">
          <span class="money-text">{{ formatMoney(totalAmount) }}</span>
          <small>共 {{ totalQuantity }} 件 / 原价 {{ formatMoney(originalAmount) }}</small>
          <small
            >商品优惠 {{ formatMoney(productDiscountAmount) }} / 订单优惠
            {{ formatMoney(orderDiscountAmount) }}</small
          >
        </div>
      </div>

      <div class="form-field">
        <label class="field-label" for="order-address">地址备注</label>
        <div v-if="selectedAddress" class="readonly-product">
          <strong>{{ selectedAddress.receiverName }} / {{ selectedAddress.receiverPhone }}</strong>
          <span>{{
            [
              selectedAddress.province,
              selectedAddress.city,
              selectedAddress.district,
              selectedAddress.detailAddress,
            ]
              .filter(Boolean)
              .join(' ')
          }}</span>
        </div>
        <t-textarea
          id="order-address"
          v-model="form.address"
          placeholder="可填写补充备注；选择客户地址后以后端快照为准"
          :maxlength="255"
          show-limit-number
          :autosize="{ minRows: 3, maxRows: 5 }"
        />
        <p v-if="fieldError.address" class="field-error">{{ fieldError.address }}</p>
      </div>

      <div class="dialog-actions">
        <t-button variant="outline" @click="dialogVisible = false">取消</t-button>
        <t-button theme="primary" type="submit" :loading="submitting">保存</t-button>
      </div>
    </form>
  </t-dialog>
</template>

<style scoped>
.order-form {
  display: grid;
  gap: 18px;
  padding-top: 4px;
}

.form-field {
  display: grid;
  gap: 8px;
}

.field-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.field-label {
  color: var(--oms-text-secondary);
  font-size: 14px;
  font-weight: 600;
}

.field-error {
  margin: 0;
  color: var(--oms-danger);
  font-size: 13px;
}

.item-rows {
  display: grid;
  gap: 10px;
}

.item-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 112px 112px 128px 36px;
  gap: 10px;
  align-items: start;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
}

.item-field {
  display: grid;
  gap: 6px;
  min-width: 0;
}

.item-field span,
.item-amount span {
  color: var(--oms-text-muted);
  font-size: 13px;
  font-weight: 600;
}

.item-amount {
  display: grid;
  gap: 8px;
  min-height: 62px;
}

.item-amount strong {
  align-self: center;
  font-size: 15px;
  white-space: nowrap;
}

.item-amount small {
  color: var(--oms-text-muted);
  font-size: 12px;
}

.item-remove {
  margin-top: 24px;
}

.readonly-product,
.amount-preview {
  display: grid;
  gap: 4px;
  padding: 12px;
  background: var(--oms-bg-raised);
  border: 1px solid var(--oms-border-soft);
  border-radius: var(--oms-radius-md);
}

.readonly-product span,
.amount-preview small,
.product-option small {
  color: var(--oms-text-muted);
}

.product-option {
  display: grid;
  gap: 2px;
  line-height: 1.35;
}

.dialog-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 6px;
}

@media (max-width: 720px) {
  .item-row {
    grid-template-columns: minmax(0, 1fr);
  }

  .item-amount {
    min-height: auto;
  }

  .item-remove {
    justify-self: start;
    margin-top: 0;
  }

  .dialog-actions {
    flex-direction: column-reverse;
  }
}
</style>
