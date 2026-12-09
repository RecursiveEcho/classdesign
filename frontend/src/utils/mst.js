export function formatCost(value) {
  if (value === null || value === undefined || value === '') {
    return '—'
  }
  const num = Number(value)
  return Number.isFinite(num) ? num.toFixed(2) : '—'
}

export function validateCostRange(minRaw, maxRaw) {
  const minText = String(minRaw ?? '').trim()
  const maxText = String(maxRaw ?? '').trim()

  if (!minText || !maxText) {
    return { valid: false, error: '请输入最低代价和最高代价。' }
  }

  if (minText.startsWith('-') || maxText.startsWith('-')) {
    return { valid: false, error: '代价不能为负数。' }
  }

  const decimalPattern = /^(?:\d+(?:\.\d*)?|\.\d+)$/
  if (
    !decimalPattern.test(minText) ||
    !decimalPattern.test(maxText) ||
    !Number.isFinite(+minText) ||
    !Number.isFinite(+maxText)
  ) {
    return { valid: false, error: '请输入有效的数字。' }
  }

  if (+minText > +maxText) {
    return { valid: false, error: '最低代价不能大于最高代价。' }
  }

  return { valid: true, min: minText, max: maxText }
}

export function computeDiffData(result) {
  if (!result) {
    return {
      primIds: new Set(),
      kruskalIds: new Set(),
      sharedEdges: [],
      primOnlyEdges: [],
      kruskalOnlyEdges: [],
      diffOnlyEdges: [],
      combinedDiffEdges: [],
    }
  }

  const primList = result.firstSelectedEdges || []
  const kruskalList = result.secondSelectedEdges || []
  const primIds = new Set(primList.map((e) => e.id))
  const kruskalIds = new Set(kruskalList.map((e) => e.id))

  const sharedEdges = []
  const primOnlyEdges = []
  const kruskalOnlyEdges = []

  for (const edge of primList) {
    if (kruskalIds.has(edge.id)) {
      sharedEdges.push({ ...edge, diffType: 'shared' })
    } else {
      primOnlyEdges.push({ ...edge, diffType: 'prim-only' })
    }
  }

  for (const edge of kruskalList) {
    if (!primIds.has(edge.id)) {
      kruskalOnlyEdges.push({ ...edge, diffType: 'kruskal-only' })
    }
  }

  const diffOnlyEdges = [...primOnlyEdges, ...kruskalOnlyEdges]
  const combinedDiffEdges = [...sharedEdges, ...primOnlyEdges, ...kruskalOnlyEdges]

  return {
    primIds,
    kruskalIds,
    sharedEdges,
    primOnlyEdges,
    kruskalOnlyEdges,
    diffOnlyEdges,
    combinedDiffEdges,
  }
}

export function computePlanMetrics(edges, result, viewMode) {
  const candidateEdges = edges || []
  const allCandidateCost = candidateEdges.reduce((sum, edge) => sum + Number(edge.cost || 0), 0)

  if (!result) {
    return {
      allCandidateCost,
      activeSelectedEdges: [],
      activeTotalCost: null,
      savedCost: null,
      compressionRate: null,
      reducedEdgeCount: null,
    }
  }

  const activeSelectedEdges =
    viewMode === 'kruskal'
      ? result.secondSelectedEdges || []
      : result.firstSelectedEdges || []

  const activeTotalCost =
    viewMode === 'kruskal' ? Number(result.secondTotal) : Number(result.firstTotal)

  const savedCost = Math.max(0, allCandidateCost - activeTotalCost)
  const compressionRate = allCandidateCost > 0 ? (savedCost / allCandidateCost) * 100 : 0
  const reducedEdgeCount = Math.max(0, candidateEdges.length - activeSelectedEdges.length)

  return {
    allCandidateCost,
    activeSelectedEdges,
    activeTotalCost,
    savedCost,
    compressionRate,
    reducedEdgeCount,
  }
}
