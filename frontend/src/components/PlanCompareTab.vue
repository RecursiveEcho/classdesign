<script setup>
import { computed } from 'vue'
import { GitCompareArrows, Check } from 'lucide-vue-next'
import { formatCost } from '../utils/mst'

const props = defineProps({
  result: { type: Object, default: null },
  viewMode: { type: String, required: true },
  diffData: { type: Object, required: true },
  metrics: { type: Object, required: true },
  diffOnly: { type: Boolean, default: false },
  activeSteps: { type: Array, default: () => [] },
  visibleStepCount: { type: Number, default: 0 },
  focusedEdgeId: { type: Number, default: null },
  candidateEdgeCount: { type: Number, default: 0 },
})

const emit = defineEmits(['update:diffOnly', 'focus-edge', 'switch-to-diff'])

const activeStepEdgeId = computed(() => {
  if (!props.activeSteps.length || props.visibleStepCount <= 0) return null
  const idx = Math.min(props.visibleStepCount, props.activeSteps.length) - 1
  return props.activeSteps[idx]?.id ?? null
})

const displayEdges = computed(() => {
  if (!props.result) return []
  if (props.viewMode === 'prim') {
    return (props.result.firstSelectedEdges || []).map((e) => ({
      ...e,
      diffType: props.diffData.kruskalIds.has(e.id) ? 'shared' : 'prim-only',
    }))
  }
  if (props.viewMode === 'kruskal') {
    return (props.result.secondSelectedEdges || []).map((e) => ({
      ...e,
      diffType: props.diffData.primIds.has(e.id) ? 'shared' : 'kruskal-only',
    }))
  }
  return props.diffOnly
    ? props.diffData.diffOnlyEdges
    : props.diffData.combinedDiffEdges
})

function tagLabel(diffType) {
  if (diffType === 'prim-only') return '仅 Prim'
  if (diffType === 'kruskal-only') return '仅 Kruskal'
  return '共同选中'
}

function onToggleDiffOnly(e) {
  const checked = e.target.checked
  emit('update:diffOnly', checked)
  if (checked && props.viewMode !== 'diff') {
    emit('switch-to-diff')
  }
}
</script>

<template>
  <div class="tab-body">
    <template v-if="result">
      <div class="kpi-grid">
        <div class="kpi-card">
          <span>当前方案总代价</span>
          <strong>{{ formatCost(metrics.activeTotalCost) }}</strong>
          <small :class="result.sameTotalCost ? 'tag-ok' : 'tag-warn'">
            <Check v-if="result.sameTotalCost" :size="12" />
            {{ result.sameTotalCost ? 'Prim / Kruskal 总价一致' : '两算法总价存在差异' }}
          </small>
        </div>

        <div class="kpi-card">
          <span>成本节省额</span>
          <strong>{{ formatCost(metrics.savedCost) }}</strong>
          <small>全图候选总价 {{ formatCost(metrics.allCandidateCost) }}</small>
        </div>

        <div class="kpi-card">
          <span>成本压缩率</span>
          <strong>{{ metrics.compressionRate.toFixed(1) }}%</strong>
          <small>相对全图直接铺设</small>
        </div>

        <div class="kpi-card">
          <span>减少冗余管道</span>
          <strong>{{ metrics.reducedEdgeCount }} 条</strong>
          <small>候选 {{ candidateEdgeCount }} 条 → 选中 {{ metrics.activeSelectedEdges.length }} 条</small>
        </div>
      </div>

      <section class="diff-summary-card">
        <div class="diff-summary-head">
          <span class="diff-title">
            <GitCompareArrows :size="15" />
            算法选边差异统计
          </span>
          <label class="diff-switch">
            <input
              type="checkbox"
              :checked="diffOnly"
              @change="onToggleDiffOnly"
            />
            <span>仅看差异边</span>
          </label>
        </div>

        <div class="diff-pills">
          <span class="diff-pill is-shared">
            共同选中 {{ diffData.sharedEdges.length }} 条
          </span>
          <span class="diff-pill is-prim-only">
            仅 Prim {{ diffData.primOnlyEdges.length }} 条
          </span>
          <span class="diff-pill is-kruskal-only">
            仅 Kruskal {{ diffData.kruskalOnlyEdges.length }} 条
          </span>
        </div>

        <div class="algo-totals-row">
          <span>Prim：<b>{{ formatCost(result.firstTotal) }}</b>（{{ result.firstSelectedEdges.length }} 条）</span>
          <span>Kruskal：<b>{{ formatCost(result.secondTotal) }}</b>（{{ result.secondSelectedEdges.length }} 条）</span>
        </div>
      </section>

      <div class="list-section-head">
        <h3>
          {{
            viewMode === 'diff'
              ? diffOnly
                ? '差异管道清单'
                : '双算法叠加管道清单'
              : viewMode === 'kruskal'
                ? 'Kruskal 选中管道'
                : 'Prim 选中管道'
          }}
        </h3>
        <span>共 {{ displayEdges.length }} 条（点击行高亮）</span>
      </div>

      <div v-if="!displayEdges.length" class="empty-box">
        Prim 与 Kruskal 选中的管道完全一致，当前没有差异边。
      </div>

      <ul v-else class="edge-list">
        <li
          v-for="(edge, idx) in displayEdges"
          :key="`${edge.id}-${edge.diffType}`"
        >
          <button
            type="button"
            class="edge-item"
            :class="{
              'is-focused': focusedEdgeId === edge.id,
              'is-step-active': activeStepEdgeId === edge.id,
            }"
            @click="emit('focus-edge', edge.id)"
          >
            <span class="edge-order">{{ idx + 1 }}</span>
            <div class="edge-main">
              <div class="edge-route">
                <strong>{{ edge.areaAName }} — {{ edge.areaBName }}</strong>
                <span class="edge-id">#{{ edge.id }}</span>
              </div>
              <div class="edge-meta">
                <span class="diff-tag" :class="`is-${edge.diffType}`">
                  {{ tagLabel(edge.diffType) }}
                </span>
              </div>
            </div>
            <strong class="edge-cost">{{ formatCost(edge.selectedCost) }}</strong>
          </button>
        </li>
      </ul>
    </template>

    <div v-else class="empty-box">
      点击顶部「计算方案」按钮，运行 Prim 与 Kruskal 算法并对比选边结果。
    </div>
  </div>
</template>
