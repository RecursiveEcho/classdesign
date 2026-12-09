<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import {
  RotateCcw,
  AlertCircle,
  MousePointer2,
  GitCompareArrows,
  MapPin,
  Search,
  X,
} from 'lucide-vue-next'
import NetworkScene from './NetworkScene.vue'
import TopToolbar from './components/TopToolbar.vue'
import PlaybackBar from './components/PlaybackBar.vue'
import PlanCompareTab from './components/PlanCompareTab.vue'
import AreaDetailTab from './components/AreaDetailTab.vue'
import CostQueryTab from './components/CostQueryTab.vue'
import { fetchAreas, fetchEdges, fetchEdgesByCost, compareMst } from './utils/api'
import { validateCostRange, computeDiffData, computePlanMetrics } from './utils/mst'

const areas = ref([])
const edges = ref([])
const result = ref(null)

const viewMode = ref('prim')
const diffOnly = ref(false)
const activeTab = ref('compare')

const selectedAreaId = ref(null)
const focusedEdgeId = ref(null)

const queryMin = ref('')
const queryMax = ref('')
const queryError = ref('')
const queryResult = ref(null)
const querying = ref(false)

const loading = ref(false)
const calculating = ref(false)
const error = ref('')
const sceneError = ref(false)

const visibleStepCount = ref(0)
const isPlaying = ref(false)
const networkRef = ref(null)

let playTimer = null

const diffData = computed(() => computeDiffData(result.value))
const primEdgeIds = computed(() => Array.from(diffData.value.primIds))
const kruskalEdgeIds = computed(() => Array.from(diffData.value.kruskalIds))
const metrics = computed(() => computePlanMetrics(edges.value, result.value, viewMode.value))

const activeSteps = computed(() => {
  if (!result.value) return []
  if (viewMode.value === 'prim') {
    return (result.value.firstSelectedEdges || []).map((e) => ({ ...e, diffType: 'prim' }))
  }
  if (viewMode.value === 'kruskal') {
    return (result.value.secondSelectedEdges || []).map((e) => ({ ...e, diffType: 'kruskal' }))
  }
  return diffOnly.value
    ? diffData.value.diffOnlyEdges
    : diffData.value.combinedDiffEdges
})

const filteredEdgeIds = computed(() =>
  queryResult.value === null ? null : queryResult.value.map((e) => e.id),
)

const inspectorTabs = [
  { id: 'compare', label: '方案对比', icon: GitCompareArrows },
  { id: 'detail', label: '居民区详情', icon: MapPin },
  { id: 'query', label: '代价查询', icon: Search },
]

function stopPlayback() {
  if (playTimer !== null) {
    clearInterval(playTimer)
    playTimer = null
  }
  isPlaying.value = false
}

function startPlayback(fromBeginning = true) {
  stopPlayback()
  const total = activeSteps.value.length
  if (!total) {
    visibleStepCount.value = 0
    return
  }

  const reduced =
    typeof window !== 'undefined' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches

  if (reduced) {
    visibleStepCount.value = total
    return
  }

  if (fromBeginning) {
    visibleStepCount.value = 0
  } else if (visibleStepCount.value >= total) {
    visibleStepCount.value = 0
  }

  isPlaying.value = true
  playTimer = setInterval(() => {
    if (visibleStepCount.value < activeSteps.value.length) {
      visibleStepCount.value += 1
    } else {
      stopPlayback()
    }
  }, 220)
}

function togglePlay() {
  if (isPlaying.value) {
    stopPlayback()
  } else {
    startPlayback(false)
  }
}

function stepPrev() {
  stopPlayback()
  visibleStepCount.value = Math.max(0, visibleStepCount.value - 1)
}

function stepNext() {
  stopPlayback()
  visibleStepCount.value = Math.min(activeSteps.value.length, visibleStepCount.value + 1)
}

function replayPlayback() {
  startPlayback(true)
}

async function loadData() {
  loading.value = true
  error.value = ''
  try {
    const [areaList, edgeList] = await Promise.all([fetchAreas(), fetchEdges()])
    areas.value = areaList
    edges.value = edgeList
    if (selectedAreaId.value !== null && !areaList.some((a) => a.id === selectedAreaId.value)) {
      selectedAreaId.value = null
    }
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}

async function calculate() {
  calculating.value = true
  error.value = ''
  stopPlayback()
  try {
    result.value = await compareMst()
    focusedEdgeId.value = null
    startPlayback(true)
  } catch (e) {
    error.value = e.message
  } finally {
    calculating.value = false
  }
}

async function refreshAll() {
  queryResult.value = null
  queryError.value = ''
  focusedEdgeId.value = null
  await loadData()
  if (!error.value && areas.value.length) {
    await calculate()
  }
}

async function runCostSearch() {
  queryError.value = ''
  const check = validateCostRange(queryMin.value, queryMax.value)
  if (!check.valid) {
    queryResult.value = null
    queryError.value = check.error
    return
  }

  querying.value = true
  try {
    queryResult.value = await fetchEdgesByCost(check.min, check.max)
    focusedEdgeId.value = null
  } catch (e) {
    queryResult.value = null
    queryError.value = e.message
  } finally {
    querying.value = false
  }
}

function clearCostFilter() {
  queryResult.value = null
  queryError.value = ''
  focusedEdgeId.value = null
}

function handleSelectArea(id) {
  selectedAreaId.value = id
  if (id !== null) {
    activeTab.value = 'detail'
  }
}

function handleFocusEdge(edgeId) {
  focusedEdgeId.value = focusedEdgeId.value === edgeId ? null : edgeId
  if (focusedEdgeId.value !== null) {
    const idx = activeSteps.value.findIndex((s) => s.id === focusedEdgeId.value)
    if (idx >= 0 && visibleStepCount.value <= idx) {
      stopPlayback()
      visibleStepCount.value = idx + 1
    }
  }
}

watch(viewMode, () => {
  focusedEdgeId.value = null
  if (result.value) {
    startPlayback(true)
  }
})

watch(diffOnly, () => {
  if (viewMode.value === 'diff' && result.value) {
    startPlayback(true)
  }
})

onMounted(async () => {
  await loadData()
  if (!error.value && areas.value.length) {
    selectedAreaId.value = areas.value[0].id
    await calculate()
  }
})

onBeforeUnmount(() => {
  stopPlayback()
})
</script>

<template>
  <div class="app-shell">
    <TopToolbar
      v-model:view-mode="viewMode"
      :area-count="areas.length"
      :edge-count="edges.length"
      :total-cost="metrics.activeTotalCost"
      :compression-rate="metrics.compressionRate"
      :has-result="Boolean(result)"
      :loading="loading"
      :calculating="calculating"
      @calculate="calculate"
      @refresh="refreshAll"
    />

    <div v-if="error" class="global-error" role="alert">
      <AlertCircle :size="16" />
      <span>{{ error }}</span>
      <button type="button" @click="refreshAll">重试</button>
    </div>

    <main class="workspace-grid">
      <section class="stage-card">
        <div class="stage-head">
          <div class="stage-title-group">
            <h1>居民区三维管道网络</h1>
            <div class="stage-legend">
              <span><i class="legend-dot is-selected" />选中居民区</span>
              <span><i class="legend-dot" />居民区</span>
              <span v-if="viewMode === 'diff'">
                <i class="legend-line is-shared" />共同选中
              </span>
              <span v-if="viewMode === 'diff'">
                <i class="legend-line is-prim" />仅 Prim
              </span>
              <span v-if="viewMode === 'diff'">
                <i class="legend-line is-kruskal" />仅 Kruskal
              </span>
              <span v-else>
                <i class="legend-line is-shared" />方案选中
              </span>
              <span><i class="legend-line is-candidate" />候选管道</span>
            </div>
          </div>

          <div class="stage-tools">
            <span v-if="queryResult !== null" class="active-filter-chip">
              代价筛选：{{ queryResult.length }} 条
              <button
                type="button"
                aria-label="清除代价筛选"
                @click="clearCostFilter"
              >
                <X :size="12" />
              </button>
            </span>

            <button
              type="button"
              class="icon-btn"
              title="重置视角"
              aria-label="重置视角"
              @click="networkRef?.reset()"
            >
              <RotateCcw :size="16" />
            </button>
          </div>
        </div>

        <div class="canvas-stage">
          <NetworkScene
            ref="networkRef"
            :areas="areas"
            :edges="edges"
            :view-mode="viewMode"
            :prim-edge-ids="primEdgeIds"
            :kruskal-edge-ids="kruskalEdgeIds"
            :active-steps="activeSteps"
            :visible-step-count="visibleStepCount"
            :diff-only="diffOnly"
            :selected-area-id="selectedAreaId"
            :focused-edge-id="focusedEdgeId"
            :filtered-edge-ids="filteredEdgeIds"
            @select-area="handleSelectArea"
            @select-edge="handleFocusEdge"
            @unavailable="sceneError = true"
          />

          <div v-if="loading" class="stage-overlay-hint">正在加载居民区与管道数据…</div>
          <div v-else-if="sceneError" class="stage-overlay-hint is-error" role="alert">
            当前浏览器不支持 WebGL，无法渲染 3D 视图，请使用右侧面板查看数据。
          </div>
          <div v-else class="stage-corner-hint">
            <MousePointer2 :size="13" />
            <span>拖动旋转 · 滚轮缩放 · 点击节点或管道</span>
          </div>
        </div>

        <PlaybackBar
          :steps="activeSteps"
          :visible-count="visibleStepCount"
          :is-playing="isPlaying"
          :view-mode="viewMode"
          @toggle-play="togglePlay"
          @prev="stepPrev"
          @next="stepNext"
          @replay="replayPlayback"
        />
      </section>

      <aside class="inspector-card" aria-label="方案与详情检查器">
        <div class="inspector-tabs" role="tablist">
          <button
            v-for="tab in inspectorTabs"
            :key="tab.id"
            type="button"
            role="tab"
            class="inspector-tab"
            :class="{ active: activeTab === tab.id }"
            :aria-selected="activeTab === tab.id"
            @click="activeTab = tab.id"
          >
            <component :is="tab.icon" :size="15" />
            <span>{{ tab.label }}</span>
          </button>
        </div>

        <div class="inspector-scroll">
          <PlanCompareTab
            v-if="activeTab === 'compare'"
            :result="result"
            :view-mode="viewMode"
            :diff-data="diffData"
            :metrics="metrics"
            :diff-only="diffOnly"
            :active-steps="activeSteps"
            :visible-step-count="visibleStepCount"
            :focused-edge-id="focusedEdgeId"
            :candidate-edge-count="edges.length"
            @update:diff-only="diffOnly = $event"
            @focus-edge="handleFocusEdge"
            @switch-to-diff="viewMode = 'diff'"
          />

          <AreaDetailTab
            v-else-if="activeTab === 'detail'"
            :areas="areas"
            :edges="edges"
            :selected-area-id="selectedAreaId"
            :view-mode="viewMode"
            :prim-edge-ids="primEdgeIds"
            :kruskal-edge-ids="kruskalEdgeIds"
            :focused-edge-id="focusedEdgeId"
            @select-area="handleSelectArea"
            @focus-edge="handleFocusEdge"
          />

          <CostQueryTab
            v-else
            :areas="areas"
            :min="queryMin"
            :max="queryMax"
            :query-error="queryError"
            :query-result="queryResult"
            :querying="querying"
            :prim-edge-ids="primEdgeIds"
            :kruskal-edge-ids="kruskalEdgeIds"
            :focused-edge-id="focusedEdgeId"
            @update:min="queryMin = $event; queryError = ''"
            @update:max="queryMax = $event; queryError = ''"
            @submit="runCostSearch"
            @clear="clearCostFilter"
            @focus-edge="handleFocusEdge"
          />
        </div>
      </aside>
    </main>
  </div>
</template>
