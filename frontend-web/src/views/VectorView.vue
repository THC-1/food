<script setup>
import { onMounted, ref } from 'vue'
import { RefreshCw, Sparkles } from 'lucide-vue-next'
import LoadingState from '@/components/LoadingState.vue'
import PageShell from '@/components/PageShell.vue'
import { api, ApiError } from '@/services/api'

const loading = ref(false)
const statusLoading = ref(false)
const error = ref('')
const status = ref(null)
const result = ref(null)

async function loadStatus() {
  statusLoading.value = true
  error.value = ''
  try {
    status.value = await api.vectorStatus()
  } catch (exception) {
    error.value = exception.message
  } finally {
    statusLoading.value = false
  }
}

async function rebuild() {
  loading.value = true
  error.value = ''
  result.value = null
  try {
    result.value = await api.vectorRebuild()
    await loadStatus()
  } catch (exception) {
    error.value = exception instanceof ApiError ? exception.message : exception.message
  } finally {
    loading.value = false
  }
}

onMounted(loadStatus)
</script>

<template>
  <PageShell
    title="向量索引"
    description="查看当前菜品向量数据，自动同步新上架菜品，并可手动触发一次全量重建。"
  >
    <template #actions>
      <button class="secondary-button" type="button" :disabled="statusLoading" @click="loadStatus">
        <RefreshCw :size="16" />
        刷新数据
      </button>
      <button class="primary-button" type="button" :disabled="loading" @click="rebuild">
        <Sparkles :size="16" />
        执行重建
      </button>
    </template>

    <LoadingState :loading="statusLoading" :error="error">
      <div class="vector-layout">
        <section class="panel-card vector-summary">
          <div class="panel-title">
            <h3>索引概览</h3>
            <span>Qdrant / embedding</span>
          </div>
          <div class="vector-metrics">
            <article>
              <strong>{{ status?.indexableCount ?? 0 }}</strong>
              <span>可索引菜品</span>
            </article>
            <article>
              <strong>{{ status?.indexedCount ?? 0 }}</strong>
              <span>已入库向量</span>
            </article>
            <article>
              <strong>{{ status?.pendingCount ?? 0 }}</strong>
              <span>待同步差值</span>
            </article>
            <article>
              <strong>{{ result?.indexedCount ?? 0 }}</strong>
              <span>本次已索引</span>
            </article>
            <article>
              <strong>{{ result?.failedCount ?? 0 }}</strong>
              <span>本次失败</span>
            </article>
            <article>
              <strong>{{ result?.deletedCount ?? 0 }}</strong>
              <span>已清理失效向量</span>
            </article>
          </div>
        </section>

        <section class="panel-card">
          <div class="panel-title">
            <h3>重建结果</h3>
            <span>最近一次执行</span>
          </div>
          <div class="vector-log" v-if="result">
            <p>已索引：{{ result.indexedCount }}</p>
            <p>失败：{{ result.failedCount }}</p>
            <p>删除：{{ result.deletedCount }}</p>
            <p v-if="result.failedDishIds?.length">失败菜品：{{ result.failedDishIds.join(', ') }}</p>
            <p v-if="result.deleteFailedDishIds?.length">删除失败菜品：{{ result.deleteFailedDishIds.join(', ') }}</p>
          </div>
          <div v-else class="state-card">还没有执行过重建</div>
        </section>
      </div>
    </LoadingState>
  </PageShell>
</template>
