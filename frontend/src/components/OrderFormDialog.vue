<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { createOrderApi, updateOrderApi } from '@/api/orders'
import { listProductsApi } from '@/api/products'
import { listCustomerAddresses, listCustomers } from '@/api/customers'
import type { CustomerAddress, CustomerRecord, OrderRecord, Product } from '@/api/types'
import { ApiBusinessError } from '@/api/types'
import { formatMoney } from '@/utils/format'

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
const fieldError = reactive({
  productId: '',
  customerId: '',
  customerAddressId: '',
  quantity: '',
  address: '',
})

const form = reactive<{
  productId?: number
  customerId?: number
  customerAddressId?: number
  quantity: number
  address: string
}>({
  productId: undefined,
  customerId: undefined,
  customerAddressId: undefined,
  quantity: 1,
  address: '',
})

const isEdit = computed(() => props.mode === 'edit')
const selectedProduct = computed(() => products.value.find((item) => item.id === form.productId))
const selectedAddress = computed(() => addresses.value.find((item) => item.id === form.customerAddressId))
const unitPrice = computed(() => Number(isEdit.value ? props.order?.unitPrice || 0 : selectedProduct.value?.price || 0))
const totalAmount = computed(() => unitPrice.value * Number(form.quantity || 0))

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
  fieldError.productId = ''
  fieldError.customerId = ''
  fieldError.customerAddressId = ''
  fieldError.quantity = ''
  fieldError.address = ''
}

function resetForm() {
  clearErrors()

  if (isEdit.value && props.order) {
    form.productId = props.order.productId
    form.customerId = props.order.customerId
    form.customerAddressId = props.order.customerAddressId
    form.quantity = props.order.quantity
    form.address = props.order.address || ''
    return
  }

  form.productId = undefined
  form.customerId = undefined
  form.customerAddressId = undefined
  form.quantity = 1
  form.address = ''
}

function validateForm() {
  clearErrors()

  if (!isEdit.value && !form.productId) {
    fieldError.productId = '请选择产品'
  }

  if (!isEdit.value && !form.customerId) {
    fieldError.customerId = '请选择客户'
  }

  if (form.customerId && !form.customerAddressId) {
    fieldError.customerAddressId = '请选择客户地址'
  }

  if (!Number.isInteger(Number(form.quantity)) || Number(form.quantity) < 1) {
    fieldError.quantity = '数量必须为大于 0 的整数'
  }

  if (form.address.length > 255) {
    fieldError.address = '收货地址/备注最多 255 个字符'
  }

  return !fieldError.productId && !fieldError.quantity && !fieldError.address
}

async function submitOrder() {
  if (!validateForm()) {
    return
  }

  submitting.value = true

  try {
    if (isEdit.value && props.order) {
      await updateOrderApi(props.order.id, {
        quantity: Number(form.quantity),
        customerId: form.customerId,
        customerAddressId: form.customerAddressId,
        address: form.address.trim(),
      })
      MessagePlugin.success('订单修改成功')
    } else {
      await createOrderApi({
        productId: Number(form.productId),
        customerId: form.customerId,
        customerAddressId: form.customerAddressId,
        quantity: Number(form.quantity),
        address: form.address.trim(),
      })
      MessagePlugin.success('订单创建成功')
    }

    emit('saved')
    dialogVisible.value = false
  } catch (error) {
    if (error instanceof ApiBusinessError && error.code === 400) {
      fieldError.quantity = error.message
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
  },
)

watch(
  () => form.customerId,
  async (customerId, oldCustomerId) => {
    if (!dialogVisible.value || customerId === oldCustomerId) return
    await loadAddresses(customerId)
  },
)
</script>

<template>
  <t-dialog
    v-model:visible="dialogVisible"
    attach="body"
    :header="isEdit ? '编辑订单' : '新增订单'"
    width="520px"
    :footer="false"
    destroy-on-close
  >
    <form class="order-form" @submit.prevent="submitOrder">
      <div class="form-field">
        <label class="field-label" for="order-product">产品</label>
        <div v-if="isEdit && props.order" class="readonly-product">
          <strong>{{ props.order.productNameSnapshot || props.order.productName }}</strong>
          <span>
            {{ [props.order.productNoSnapshot, props.order.productSpecSnapshot, props.order.productUnitSnapshot].filter(Boolean).join(' / ') || '商品快照未补充' }}
          </span>
          <span>单价快照：{{ formatMoney(props.order.unitPrice) }}</span>
        </div>
        <t-select
          v-else
          id="order-product"
          v-model="form.productId"
          :loading="productsLoading"
          placeholder="请选择产品"
          :popup-props="{ overlayClassName: 'oms-product-select-popup' }"
          clearable
          filterable
        >
          <t-option v-for="product in products" :key="product.id" :value="product.id" :label="product.name">
            <div class="product-option">
              <span>{{ product.name }}</span>
              <small>{{ [product.productNo, product.spec, product.unit].filter(Boolean).join(' / ') || '未配置规格' }}</small>
              <small>
                {{ formatMoney(product.price) }} / 库存 {{ product.stock }}
                {{ product.discountAllowed === false ? ' / 禁止优惠' : '' }}
              </small>
            </div>
          </t-option>
        </t-select>
        <p v-if="fieldError.productId" class="field-error">{{ fieldError.productId }}</p>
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
          <t-option v-for="customer in customers" :key="customer.id" :value="customer.id" :label="customer.name">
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
          <t-option v-for="address in addresses" :key="address.id" :value="address.id" :label="address.detailAddress">
            <div class="product-option">
              <span>{{ address.receiverName }} / {{ address.receiverPhone }}</span>
              <small>{{ [address.province, address.city, address.district, address.detailAddress].filter(Boolean).join(' ') }}</small>
            </div>
          </t-option>
        </t-select>
        <p v-if="fieldError.customerAddressId" class="field-error">{{ fieldError.customerAddressId }}</p>
      </div>

      <div class="form-field">
        <label class="field-label" for="order-quantity">数量</label>
        <t-input-number
          id="order-quantity"
          v-model="form.quantity"
          :min="1"
          :decimal-places="0"
          theme="row"
          align="center"
        />
        <p v-if="fieldError.quantity" class="field-error">{{ fieldError.quantity }}</p>
      </div>

      <div class="form-field">
        <span class="field-label">金额</span>
        <div class="amount-preview">
          <span class="money-text">{{ formatMoney(totalAmount) }}</span>
          <small>按当前单价和数量自动计算</small>
        </div>
      </div>

      <div class="form-field">
        <label class="field-label" for="order-address">地址备注</label>
        <div v-if="selectedAddress" class="readonly-product">
          <strong>{{ selectedAddress.receiverName }} / {{ selectedAddress.receiverPhone }}</strong>
          <span>{{ [selectedAddress.province, selectedAddress.city, selectedAddress.district, selectedAddress.detailAddress].filter(Boolean).join(' ') }}</span>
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
</style>
