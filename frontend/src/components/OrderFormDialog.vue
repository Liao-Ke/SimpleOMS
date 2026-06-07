<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { MessagePlugin } from 'tdesign-vue-next'
import { createOrderApi, updateOrderApi } from '@/api/orders'
import { listProductsApi } from '@/api/products'
import type { OrderRecord, Product } from '@/api/types'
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
const productsLoading = ref(false)
const submitting = ref(false)
const fieldError = reactive({
  productId: '',
  quantity: '',
  address: '',
})

const form = reactive<{
  productId?: number
  quantity: number
  address: string
}>({
  productId: undefined,
  quantity: 1,
  address: '',
})

const isEdit = computed(() => props.mode === 'edit')
const selectedProduct = computed(() => products.value.find((item) => item.id === form.productId))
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

function clearErrors() {
  fieldError.productId = ''
  fieldError.quantity = ''
  fieldError.address = ''
}

function resetForm() {
  clearErrors()

  if (isEdit.value && props.order) {
    form.productId = props.order.productId
    form.quantity = props.order.quantity
    form.address = props.order.address || ''
    return
  }

  form.productId = undefined
  form.quantity = 1
  form.address = ''
}

function validateForm() {
  clearErrors()

  if (!isEdit.value && !form.productId) {
    fieldError.productId = '请选择产品'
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
        address: form.address.trim(),
      })
      MessagePlugin.success('订单修改成功')
    } else {
      await createOrderApi({
        productId: Number(form.productId),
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
          <strong>{{ props.order.productName }}</strong>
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
              <small>{{ formatMoney(product.price) }} / 库存 {{ product.stock }}</small>
            </div>
          </t-option>
        </t-select>
        <p v-if="fieldError.productId" class="field-error">{{ fieldError.productId }}</p>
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
        <label class="field-label" for="order-address">收货地址/备注</label>
        <t-textarea
          id="order-address"
          v-model="form.address"
          placeholder="请输入收货地址或备注"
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
