<script setup>
import { computed } from 'vue'
import { Play, Pause, SkipBack, SkipForward, RotateCcw } from 'lucide-vue-next'
import { formatCost } from '../utils/mst'

const props = defineProps({
  steps: { type: Array, default: () => [] },
  visibleCount: { type: Number, default: 0 },
  isPlaying: { type: Boolean, default: false },
  viewMode: { type: String, default: 'prim' },
})

const emit = defineEmits(['toggle-play', 'prev', 'next', 'replay'])

const currentStepEdge = computed(() => {
  if (!props.steps.length || props.visibleCount <= 0) return null
  return props.steps[Math.min(props.visibleCount, props.steps.length) - 1]
})
</script>

<template>
  <div v-if="steps.length" class="playback-bar">
    <div class="playback-controls">
      <button
        type="button"
        class="pb-btn pb-btn-primary"
        :title="isPlaying ? '暂停播放' : '播放选边过程'"
        :aria-label="isPlaying ? '暂停播放' : '播放选边过程'"
        @click="emit('toggle-play')"
      >
        <Pause v-if="isPlaying" :size="14" />
        <Play v-else :size="14" fill="currentColor" />
        <span>{{ isPlaying ? '暂停' : '播放' }}</span>
      </button>

      <button
        type="button"
        class="pb-btn"
        title="上一步"
        aria-label="上一步"
        :disabled="visibleCount <= 0"
        @click="emit('prev')"
      >
        <SkipBack :size="14" />
      </button>

      <button
        type="button"
        class="pb-btn"
        title="下一步"
        aria-label="下一步"
        :disabled="visibleCount >= steps.length"
        @click="emit('next')"
      >
        <SkipForward :size="14" />
      </button>

      <button
        type="button"
        class="pb-btn"
        title="重播"
        aria-label="重播"
        @click="emit('replay')"
      >
        <RotateCcw :size="14" />
        <span>重播</span>
      </button>
    </div>

    <div class="playback-status">
      <span class="step-counter">{{ visibleCount }} / {{ steps.length }}</span>
      <span v-if="currentStepEdge" class="step-edge-pill">
        #{{ currentStepEdge.id }} · {{ currentStepEdge.areaAName }} — {{ currentStepEdge.areaBName }}
        <b>{{ formatCost(currentStepEdge.selectedCost) }}</b>
      </span>
      <span v-else class="step-edge-pill is-idle">点击播放或单步查看选中管道</span>
    </div>

    <p class="playback-note">
      按返回结果顺序演示{{ viewMode === 'diff' ? '（先展示共同边，再展示差异边）' : '' }}；等权边场景下不同算法可能选边不同。
    </p>
  </div>
</template>
