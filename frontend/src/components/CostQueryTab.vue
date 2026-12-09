<script setup>
import { computed } from 'vue'
import { Search, X, Filter } from 'lucide-vue-next'
import { formatCost } from '../utils/mst'

const props = defineProps({
  areas: { type: Array, default: () => [] },
  min: { type: String, default: '' },
  max: { type: String, default: '' },
  queryError: { type: String, default: '' },
  queryResult: { type: Array, default: null },
  querying: { type: Boolean, default: false },
  primEdgeIds: { type: Array, default: () => [] },
  kruskalEdgeIds: { type: Array, default: () => [] },
  focusedEdgeId: { type: Number, default: null },
})

const emit = defineEmits([
  'update:min',
  'update:max',
  'submit',
  'clear',
  'focus-edge',
])

const areaNameMap = computed(() => new Map(props.areas.map((a) => [a.id, a.name])))
const primSet = computed(() => new Set(props.primEdgeIds))
const kruskalSet = computed(() => new Set(props.kruskalEdgeIds))

function areaName(id) {
  return areaNameMap.value.get(id) || `居民区 ${id}`
}

function edgePlanTag(edgeId) {
  const inPrim = primSet.value.has(edgeId)
  const inKruskal = kruskalSet.value.has(edgeId)
  if (inPrim && inKruskal) return { text: '共同选中', cls: 'is-shared' }
  if (inPrim) return { text: '仅 Prim', cls: 'is-prim-only' }
  if (inKruskal) return { text: '仅 Kruskal', cls: 'is-kruskal-only' }
  return { text: '未入选', cls: 'is-idle' }
}
</script>

<template>
  <div class="tab-body">
    <form class="query-form" novalidate @submit.prevent="emit('submit')">
      <p class="query-desc">
        输入最低和最高代价，检索区间内的候选管道并同步在 3D 场景中高亮显示。
      </p>

      <div class="query-inputs">
        <label class="field-group">
          <span>最低代价</span>
          <input
            :value="min"
            type="text"
            inputmode="decimal"
            placeholder="例如 0"
            @input="emit('update:min', $event.target.value)"
          />
        </label>

        <label class="field-group">
          <span>最高代价</span>
          <input
            :value="max"
            type="text"
            inputmode="decimal"
            placeholder="例如 20"
            @input="emit('update:max', $event.target.value)"
          />
        </label>
      </div>

      <div class="query-actions">
        <button type="submit" class="btn-primary" :disabled="querying">
          <Search :size="15" />
          {{ querying ? '查询中…' : '查询管道' }}
        </button>

        <button
          v-if="queryResult !== null"
          type="button"
          class="btn-ghost"
          @click="emit('clear')"
        >
          <X :size="15" />
          清除筛选
        </button>
      </div>
    </form>

    <div v-if="queryError" class="inline-alert" role="alert">
      {{ queryError }}
    </div>

    <template v-if="queryResult !== null">
      <div class="filter-banner">
        <Filter :size="14" />
        <span>已筛选出 {{ queryResult.length }} 条管道，3D 画布已高亮命中边</span>
      </div>

      <div v-if="!queryResult.length" class="empty-box">
        该代价区间内没有候选管道，请调整最低或最高代价后再试。
      </div>

      <ul v-else class="edge-list">
        <li v-for="edge in queryResult" :key="edge.id">
          <button
            type="button"
            class="edge-item"
            :class="{ 'is-focused': focusedEdgeId === edge.id }"
            @click="emit('focus-edge', edge.id)"
          >
            <span class="edge-order">#{{ edge.id }}</span>
            <div class="edge-main">
              <div class="edge-route">
                <strong>{{ areaName(edge.areaAId) }} — {{ areaName(edge.areaBId) }}</strong>
              </div>
              <div class="edge-meta">
                <span class="diff-tag" :class="edgePlanTag(edge.id).cls">
                  {{ edgePlanTag(edge.id).text }}
                </span>
              </div>
            </div>
            <strong class="edge-cost">{{ formatCost(edge.cost) }}</strong>
          </button>
        </li>
      </ul>
    </template>
  </div>
</template>
