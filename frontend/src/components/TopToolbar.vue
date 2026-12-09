<script setup>
import { Network, Play, RefreshCw } from 'lucide-vue-next'
import { formatCost } from '../utils/mst'

defineProps({
  viewMode: { type: String, required: true },
  areaCount: { type: Number, default: 0 },
  edgeCount: { type: Number, default: 0 },
  totalCost: { type: Number, default: null },
  compressionRate: { type: Number, default: null },
  hasResult: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
  calculating: { type: Boolean, default: false },
})

const emit = defineEmits(['update:viewMode', 'calculate', 'refresh'])

const modeOptions = [
  { id: 'prim', label: 'Prim' },
  { id: 'kruskal', label: 'Kruskal' },
  { id: 'diff', label: '对比叠加' },
]
</script>

<template>
  <header class="topbar">
    <div class="brand">
      <span class="brand-badge">
        <Network :size="20" />
      </span>
      <div class="brand-copy">
        <strong>管道规划工作台</strong>
        <span>最小生成树敷设方案</span>
      </div>
    </div>

    <div class="segmented" role="group" aria-label="方案视图切换">
      <button
        v-for="opt in modeOptions"
        :key="opt.id"
        type="button"
        class="segmented-btn"
        :class="{ active: viewMode === opt.id }"
        :aria-pressed="viewMode === opt.id"
        @click="emit('update:viewMode', opt.id)"
      >
        {{ opt.label }}
      </button>
    </div>

    <div class="topbar-metrics" aria-label="核心数据摘要">
      <div class="metric-pill">
        <span>居民区</span>
        <strong>{{ areaCount }}</strong>
      </div>
      <div class="metric-pill">
        <span>候选管道</span>
        <strong>{{ edgeCount }}</strong>
      </div>
      <div class="metric-pill">
        <span>当前总代价</span>
        <strong>{{ formatCost(totalCost) }}</strong>
      </div>
      <div class="metric-pill">
        <span>成本压缩率</span>
        <strong>
          {{ compressionRate === null ? '—' : `${compressionRate.toFixed(1)}%` }}
        </strong>
      </div>
    </div>

    <div class="topbar-actions">
      <button
        type="button"
        class="btn-primary"
        :disabled="calculating || loading"
        @click="emit('calculate')"
      >
        <Play :size="15" fill="currentColor" />
        {{ calculating ? '计算中…' : hasResult ? '重新计算' : '计算方案' }}
      </button>
      <button
        type="button"
        class="btn-ghost"
        :disabled="loading"
        @click="emit('refresh')"
      >
        <RefreshCw :size="15" />
        {{ loading ? '刷新中…' : '刷新数据' }}
      </button>
    </div>
  </header>
</template>
