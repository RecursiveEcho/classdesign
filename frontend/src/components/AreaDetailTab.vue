<script setup>
import { computed } from 'vue'
import { MapPin, X } from 'lucide-vue-next'
import { formatCost } from '../utils/mst'

const props = defineProps({
  areas: { type: Array, default: () => [] },
  edges: { type: Array, default: () => [] },
  selectedAreaId: { type: Number, default: null },
  viewMode: { type: String, default: 'prim' },
  primEdgeIds: { type: Array, default: () => [] },
  kruskalEdgeIds: { type: Array, default: () => [] },
  focusedEdgeId: { type: Number, default: null },
})

const emit = defineEmits(['select-area', 'focus-edge'])

const areaNameMap = computed(() => new Map(props.areas.map((a) => [a.id, a.name])))
const primSet = computed(() => new Set(props.primEdgeIds))
const kruskalSet = computed(() => new Set(props.kruskalEdgeIds))

const selectedArea = computed(
  () => props.areas.find((a) => a.id === props.selectedAreaId) || null,
)

const adjacentEdges = computed(() => {
  if (props.selectedAreaId === null) return []
  return props.edges
    .filter((e) => e.areaAId === props.selectedAreaId || e.areaBId === props.selectedAreaId)
    .map((edge) => {
      const peerId = edge.areaAId === props.selectedAreaId ? edge.areaBId : edge.areaAId
      const inPrim = primSet.value.has(edge.id)
      const inKruskal = kruskalSet.value.has(edge.id)

      let isPicked = false
      let statusLabel = '未入选'
      let statusClass = 'is-idle'

      if (props.viewMode === 'prim') {
        isPicked = inPrim
        statusLabel = inPrim ? 'Prim 已选中' : '未入选'
        statusClass = inPrim ? 'is-picked' : 'is-idle'
      } else if (props.viewMode === 'kruskal') {
        isPicked = inKruskal
        statusLabel = inKruskal ? 'Kruskal 已选中' : '未入选'
        statusClass = inKruskal ? 'is-picked' : 'is-idle'
      } else {
        if (inPrim && inKruskal) {
          isPicked = true
          statusLabel = '共同选中'
          statusClass = 'is-picked'
        } else if (inPrim) {
          isPicked = true
          statusLabel = '仅 Prim'
          statusClass = 'is-prim-only'
        } else if (inKruskal) {
          isPicked = true
          statusLabel = '仅 Kruskal'
          statusClass = 'is-kruskal-only'
        }
      }

      return {
        ...edge,
        peerName: areaNameMap.value.get(peerId) || `居民区 ${peerId}`,
        isPicked,
        statusLabel,
        statusClass,
      }
    })
})

const pickedAdjacentCount = computed(
  () => adjacentEdges.value.filter((e) => e.isPicked).length,
)
</script>

<template>
  <div class="tab-body">
    <template v-if="selectedArea">
      <section class="area-hero-card">
        <div class="area-hero-top">
          <span class="area-hero-icon">
            <MapPin :size="18" />
          </span>
          <div class="area-hero-title">
            <strong>{{ selectedArea.name }}</strong>
            <span>编号 #{{ selectedArea.id }}</span>
          </div>
          <button
            type="button"
            class="btn-inline-clear"
            @click="emit('select-area', null)"
          >
            <X :size="13" />
            清除选择
          </button>
        </div>

        <div class="area-hero-stats">
          <div>
            <span>相连候选管道</span>
            <b>{{ adjacentEdges.length }} 条</b>
          </div>
          <div>
            <span>当前视图入选</span>
            <b>{{ pickedAdjacentCount }} 条</b>
          </div>
        </div>
      </section>

      <div class="list-section-head">
        <h3>相连候选管道</h3>
        <span>点击行定位管道</span>
      </div>

      <div class="detail-table">
        <div class="detail-table-head">
          <span>邻接居民区</span>
          <span>代价</span>
          <span>方案状态</span>
        </div>
        <button
          v-for="edge in adjacentEdges"
          :key="edge.id"
          type="button"
          class="detail-table-row"
          :class="{ 'is-focused': focusedEdgeId === edge.id }"
          @click="emit('focus-edge', edge.id)"
        >
          <span class="peer-name">{{ edge.peerName }}</span>
          <span class="peer-cost">{{ formatCost(edge.cost) }}</span>
          <span>
            <em class="status-pill" :class="edge.statusClass">
              {{ edge.statusLabel }}
            </em>
          </span>
        </button>
      </div>
    </template>

    <template v-else>
      <div class="empty-box">
        点击 3D 场景中的居民区球体或文字标签，查看该居民区相连的所有候选管道与入选状态；也可以从下方快速选择：
      </div>
      <div class="area-chip-grid">
        <button
          v-for="area in areas"
          :key="area.id"
          type="button"
          class="area-chip"
          @click="emit('select-area', area.id)"
        >
          <span>#{{ area.id }}</span>
          <strong>{{ area.name }}</strong>
        </button>
      </div>
    </template>
  </div>
</template>
