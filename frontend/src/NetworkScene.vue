<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/addons/controls/OrbitControls.js'
import { CSS2DRenderer, CSS2DObject } from 'three/addons/renderers/CSS2DRenderer.js'
import { formatCost } from './utils/mst'

const props = defineProps({
  areas: { type: Array, default: () => [] },
  edges: { type: Array, default: () => [] },
  viewMode: { type: String, default: 'prim' },
  primEdgeIds: { type: Array, default: () => [] },
  kruskalEdgeIds: { type: Array, default: () => [] },
  activeSteps: { type: Array, default: () => [] },
  visibleStepCount: { type: Number, default: 0 },
  diffOnly: { type: Boolean, default: false },
  selectedAreaId: { type: Number, default: null },
  focusedEdgeId: { type: Number, default: null },
  filteredEdgeIds: { type: Array, default: null },
})

const emit = defineEmits(['select-area', 'select-edge', 'unavailable'])

const COLORS = {
  groundFill: 0x081828,
  groundRing: 0x1e3c5c,
  gridMajor: 0x244769,
  gridMinor: 0x11253a,
  houseBodyDefault: 0xd5e3f0,
  houseRoofDefault: 0x3b5b7a,
  houseWindowDefault: 0xfbbf24,
  houseBodyAdjacent: 0xcbeeff,
  houseRoofAdjacent: 0x38bdf8,
  houseBodyHovered: 0xe6f6ff,
  houseRoofHovered: 0x38bdf8,
  houseBodySelected: 0xffe4d4,
  houseRoofSelected: 0xff7a3d,
  houseWindowSelected: 0xfef08a,
  housePlinth: 0x162a40,
  houseDoor: 0x1e344b,
  nodeSelected: 0xff7a3d,
  nodeHovered: 0x38bdf8,
  candidateBase: 0x4a6b8a,
  candidateHighlight: 0x7dd3fc,
  primOrShared: 0xff7a3d,
  diffShared: 0xff8547,
  diffPrimOnly: 0x38bdf8,
  diffKruskalOnly: 0xc084fc,
  costHit: 0x2dd4bf,
  edgeFocused: 0xfacc15,
}

const host = ref(null)
const hoveredNodeId = ref(null)
const hoveredEdgeId = ref(null)
const tooltipPos = ref({ x: 0, y: 0 })

let renderer = null
let labelRenderer = null
let scene = null
let camera = null
let controls = null
let resizeObserver = null
let animFrame = 0
let groundGroup = null
let topologyGroup = null
let raycaster = null
let pointer = null

let nodeHitMeshes = []
let edgeHitMeshes = []
const nodeEntries = new Map()
const edgeEntries = new Map()
const labelCleanupFns = []

let pointerIsDown = false
let downX = 0
let downY = 0
let lastActiveStepKey = ''

const areaMap = computed(() => new Map((props.areas || []).map((a) => [a.id, a])))
const primSet = computed(() => new Set(props.primEdgeIds || []))
const kruskalSet = computed(() => new Set(props.kruskalEdgeIds || []))

function prefersReducedMotion() {
  return typeof window !== 'undefined' &&
    window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function disposeGroup(group) {
  if (!group) return
  const disposedGeometries = new Set()
  const disposedMaterials = new Set()
  group.traverse((obj) => {
    if (obj.geometry && !disposedGeometries.has(obj.geometry)) {
      disposedGeometries.add(obj.geometry)
      obj.geometry.dispose()
    }
    if (obj.material) {
      const mats = Array.isArray(obj.material) ? obj.material : [obj.material]
      mats.forEach((m) => {
        if (!disposedMaterials.has(m)) {
          disposedMaterials.add(m)
          m.dispose()
        }
      })
    }
    if (obj.isCSS2DObject && obj.element?.parentNode) {
      obj.element.parentNode.removeChild(obj.element)
    }
  })
}

function createHouseNode() {
  const houseGroup = new THREE.Group()

  const plinthMat = new THREE.MeshStandardMaterial({
    color: COLORS.housePlinth,
    roughness: 0.85,
    metalness: 0.12,
  })
  const bodyMat = new THREE.MeshStandardMaterial({
    color: COLORS.houseBodyDefault,
    roughness: 0.45,
    metalness: 0.1,
    emissive: new THREE.Color(0x000000),
    emissiveIntensity: 0,
  })
  const roofMat = new THREE.MeshStandardMaterial({
    color: COLORS.houseRoofDefault,
    roughness: 0.38,
    metalness: 0.18,
    emissive: new THREE.Color(0x000000),
    emissiveIntensity: 0,
  })
  const doorMat = new THREE.MeshStandardMaterial({
    color: COLORS.houseDoor,
    roughness: 0.7,
    metalness: 0.1,
  })
  const windowMat = new THREE.MeshStandardMaterial({
    color: COLORS.houseWindowDefault,
    emissive: new THREE.Color(COLORS.houseWindowDefault),
    emissiveIntensity: 0.45,
    roughness: 0.25,
  })

  const plinth = new THREE.Mesh(new THREE.BoxGeometry(0.84, 0.08, 0.78), plinthMat)
  plinth.position.y = 0.04
  houseGroup.add(plinth)

  const body = new THREE.Mesh(new THREE.BoxGeometry(0.66, 0.46, 0.56), bodyMat)
  body.position.y = 0.31
  houseGroup.add(body)

  const roofShape = new THREE.Shape()
  roofShape.moveTo(-0.42, 0)
  roofShape.lineTo(0.42, 0)
  roofShape.lineTo(0, 0.3)
  roofShape.closePath()

  const roofGeo = new THREE.ExtrudeGeometry(roofShape, {
    depth: 0.64,
    bevelEnabled: false,
  })
  roofGeo.translate(0, 0, -0.32)
  const roof = new THREE.Mesh(roofGeo, roofMat)
  roof.position.y = 0.53
  houseGroup.add(roof)

  const chimney = new THREE.Mesh(new THREE.BoxGeometry(0.09, 0.2, 0.09), roofMat)
  chimney.position.set(0.19, 0.68, -0.13)
  houseGroup.add(chimney)

  const door = new THREE.Mesh(new THREE.BoxGeometry(0.14, 0.24, 0.03), doorMat)
  door.position.set(0, 0.2, 0.285)
  houseGroup.add(door)

  const frontBackWinGeo = new THREE.BoxGeometry(0.11, 0.11, 0.03)
  const sideWinGeo = new THREE.BoxGeometry(0.03, 0.11, 0.12)
  const frontBackPositions = [
    [-0.19, 0.36, 0.285],
    [0.19, 0.36, 0.285],
    [-0.19, 0.36, -0.285],
    [0.19, 0.36, -0.285],
  ]
  frontBackPositions.forEach(([x, y, z]) => {
    const win = new THREE.Mesh(frontBackWinGeo, windowMat)
    win.position.set(x, y, z)
    houseGroup.add(win)
  })

  const sidePositions = [
    [-0.335, 0.36, 0],
    [0.335, 0.36, 0],
  ]
  sidePositions.forEach(([x, y, z]) => {
    const win = new THREE.Mesh(sideWinGeo, windowMat)
    win.position.set(x, y, z)
    houseGroup.add(win)
  })

  return { group: houseGroup, bodyMat, roofMat, windowMat }
}

function clearLabelListeners() {
  while (labelCleanupFns.length) {
    const fn = labelCleanupFns.pop()
    fn()
  }
}

function createGround() {
  groundGroup = new THREE.Group()

  const baseDisk = new THREE.Mesh(
    new THREE.CircleGeometry(14.5, 64),
    new THREE.MeshStandardMaterial({
      color: COLORS.groundFill,
      transparent: true,
      opacity: 0.78,
      roughness: 0.92,
      metalness: 0.08,
      depthWrite: false,
    }),
  )
  baseDisk.rotation.x = -Math.PI / 2
  baseDisk.position.y = -0.35
  groundGroup.add(baseDisk)

  const outerRing = new THREE.Mesh(
    new THREE.RingGeometry(14.32, 14.5, 64),
    new THREE.MeshBasicMaterial({
      color: COLORS.groundRing,
      transparent: true,
      opacity: 0.45,
      side: THREE.DoubleSide,
      depthWrite: false,
    }),
  )
  outerRing.rotation.x = -Math.PI / 2
  outerRing.position.y = -0.345
  groundGroup.add(outerRing)

  const grid = new THREE.GridHelper(26, 26, COLORS.gridMajor, COLORS.gridMinor)
  grid.position.y = -0.34
  const gridMaterials = Array.isArray(grid.material) ? grid.material : [grid.material]
  gridMaterials.forEach((m) => {
    m.transparent = true
    m.opacity = 0.42
  })
  groundGroup.add(grid)

  scene.add(groundGroup)
}

function buildTopology() {
  if (!scene) return

  clearLabelListeners()
  if (topologyGroup) {
    scene.remove(topologyGroup)
    disposeGroup(topologyGroup)
  }

  topologyGroup = new THREE.Group()
  nodeHitMeshes = []
  edgeHitMeshes = []
  nodeEntries.clear()
  edgeEntries.clear()

  const areas = props.areas || []
  const edges = props.edges || []
  const count = Math.max(areas.length, 1)
  const positions = new Map()
  const adjacentCount = new Map()

  edges.forEach((e) => {
    adjacentCount.set(e.areaAId, (adjacentCount.get(e.areaAId) || 0) + 1)
    adjacentCount.set(e.areaBId, (adjacentCount.get(e.areaBId) || 0) + 1)
  })

  areas.forEach((area, index) => {
    const angle = (2 * Math.PI * index) / count - Math.PI / 2
    const radiusX = count > 16 ? 10.6 : 9.2
    const radiusZ = count > 16 ? 6.4 : 5.4
    const pos = new THREE.Vector3(Math.cos(angle) * radiusX, 0, Math.sin(angle) * radiusZ)
    positions.set(area.id, pos)

    const house = createHouseNode()
    house.group.position.set(pos.x, -0.34, pos.z)
    house.group.rotation.y = Math.atan2(-pos.x, -pos.z)
    topologyGroup.add(house.group)

    const ring = new THREE.Mesh(
      new THREE.RingGeometry(0.6, 0.74, 32),
      new THREE.MeshBasicMaterial({
        color: COLORS.nodeSelected,
        transparent: true,
        opacity: 0.85,
        side: THREE.DoubleSide,
        depthWrite: false,
      }),
    )
    ring.rotation.x = -Math.PI / 2
    ring.position.set(pos.x, -0.33, pos.z)
    ring.visible = false
    topologyGroup.add(ring)

    const hitMesh = new THREE.Mesh(
      new THREE.BoxGeometry(0.95, 0.95, 0.95),
      new THREE.MeshBasicMaterial({
        colorWrite: false,
        depthWrite: false,
      }),
    )
    hitMesh.position.set(pos.x, 0.12, pos.z)
    hitMesh.userData = { kind: 'node', id: area.id }
    topologyGroup.add(hitMesh)
    nodeHitMeshes.push(hitMesh)

    const labelEl = document.createElement('button')
    labelEl.type = 'button'
    labelEl.className = 'scene-node-label'
    labelEl.textContent = area.name
    labelEl.title = `${area.name} (#${area.id})`

    const onLabelClick = (ev) => {
      ev.stopPropagation()
      emit('select-area', area.id)
    }
    const onLabelEnter = () => {
      hoveredNodeId.value = area.id
      hoveredEdgeId.value = null
      updateTooltipFromElement(labelEl)
    }
    const onLabelLeave = () => {
      if (hoveredNodeId.value === area.id) {
        hoveredNodeId.value = null
      }
    }

    labelEl.addEventListener('click', onLabelClick)
    labelEl.addEventListener('pointerenter', onLabelEnter)
    labelEl.addEventListener('pointerleave', onLabelLeave)
    labelCleanupFns.push(() => {
      labelEl.removeEventListener('click', onLabelClick)
      labelEl.removeEventListener('pointerenter', onLabelEnter)
      labelEl.removeEventListener('pointerleave', onLabelLeave)
    })

    const labelObj = new CSS2DObject(labelEl)
    labelObj.position.copy(pos).add(new THREE.Vector3(0, 0.88, 0))
    topologyGroup.add(labelObj)

    nodeEntries.set(area.id, {
      area,
      group: house.group,
      bodyMat: house.bodyMat,
      roofMat: house.roofMat,
      windowMat: house.windowMat,
      ring,
      labelObj,
      labelEl,
      adjacentTotal: adjacentCount.get(area.id) || 0,
    })
  })

  const upVec = new THREE.Vector3(0, 1, 0)

  edges.forEach((edge) => {
    const posA = positions.get(edge.areaAId)
    const posB = positions.get(edge.areaBId)
    if (!posA || !posB) return

    const dir = new THREE.Vector3().subVectors(posB, posA)
    const length = dir.length()
    if (length < 0.0001) return

    const quat = new THREE.Quaternion().setFromUnitVectors(upVec, dir.clone().normalize())
    const mid = new THREE.Vector3().addVectors(posA, posB).multiplyScalar(0.5)

    const lineGeo = new THREE.BufferGeometry().setFromPoints([posA, posB])
    const candidateLine = new THREE.Line(
      lineGeo,
      new THREE.LineDashedMaterial({
        color: COLORS.candidateBase,
        dashSize: 0.24,
        gapSize: 0.16,
        transparent: true,
        opacity: 0.28,
      }),
    )
    candidateLine.computeLineDistances()
    topologyGroup.add(candidateLine)

    const pipeGeo = new THREE.CylinderGeometry(0.068, 0.068, 1, 12)
    pipeGeo.translate(0, 0.5, 0)
    const pipeMesh = new THREE.Mesh(
      pipeGeo,
      new THREE.MeshStandardMaterial({
        color: COLORS.primOrShared,
        roughness: 0.3,
        metalness: 0.25,
        emissive: new THREE.Color(COLORS.primOrShared),
        emissiveIntensity: 0.2,
        transparent: true,
        opacity: 1,
      }),
    )
    pipeMesh.position.copy(posA)
    pipeMesh.quaternion.copy(quat)
    pipeMesh.visible = false
    topologyGroup.add(pipeMesh)

    const glowGeo = new THREE.CylinderGeometry(0.125, 0.125, 1, 12)
    glowGeo.translate(0, 0.5, 0)
    const glowMesh = new THREE.Mesh(
      glowGeo,
      new THREE.MeshBasicMaterial({
        color: COLORS.primOrShared,
        transparent: true,
        opacity: 0.22,
        depthWrite: false,
      }),
    )
    glowMesh.position.copy(posA)
    glowMesh.quaternion.copy(quat)
    glowMesh.visible = false
    topologyGroup.add(glowMesh)

    const hitMesh = new THREE.Mesh(
      new THREE.CylinderGeometry(0.22, 0.22, length, 8),
      new THREE.MeshBasicMaterial({
        colorWrite: false,
        depthWrite: false,
      }),
    )
    hitMesh.position.copy(mid)
    hitMesh.quaternion.copy(quat)
    hitMesh.userData = { kind: 'edge', id: edge.id }
    topologyGroup.add(hitMesh)
    edgeHitMeshes.push(hitMesh)

    const badgeEl = document.createElement('div')
    badgeEl.className = 'scene-cost-badge'
    badgeEl.textContent = formatCost(edge.cost)
    const badgeObj = new CSS2DObject(badgeEl)
    badgeObj.position.set(mid.x, 0.34, mid.z)
    badgeObj.visible = false
    topologyGroup.add(badgeObj)

    edgeEntries.set(edge.id, {
      edge,
      length,
      candidateLine,
      pipeMesh,
      glowMesh,
      badgeObj,
      badgeEl,
      activeInPlan: false,
      growStart: 0,
      currentGrowth: 1,
    })
  })

  scene.add(topologyGroup)
  lastActiveStepKey = ''
  applyVisualState()
}

function updateTooltipFromElement(el) {
  if (!host.value || !el) return
  const hostRect = host.value.getBoundingClientRect()
  const elRect = el.getBoundingClientRect()
  tooltipPos.value = clampTooltipPosition(
    elRect.left - hostRect.left + elRect.width / 2 + 12,
    elRect.top - hostRect.top - 10,
    hostRect.width,
    hostRect.height,
  )
}

function clampTooltipPosition(rawX, rawY, width, height) {
  const maxX = Math.max(16, width - 228)
  const maxY = Math.max(16, height - 110)
  return {
    x: Math.max(12, Math.min(rawX, maxX)),
    y: Math.max(12, Math.min(rawY, maxY)),
  }
}

function applyVisualState() {
  if (!topologyGroup) return

  const steps = props.activeSteps || []
  const count = Math.max(0, Math.min(props.visibleStepCount || 0, steps.length))
  const visibleStepMap = new Map()
  for (let i = 0; i < count; i += 1) {
    visibleStepMap.set(steps[i].id, {
      stepIndex: i,
      diffType: steps[i].diffType || 'prim',
    })
  }
  const latestStepId = count > 0 ? steps[count - 1].id : null
  const stepKey = `${props.viewMode}:${steps.map((s) => s.id).join(',')}`
  const sequenceChanged = stepKey !== lastActiveStepKey
  lastActiveStepKey = stepKey

  const filteredSet = props.filteredEdgeIds === null ? null : new Set(props.filteredEdgeIds)
  const selectedArea = props.selectedAreaId
  const focusedEdge = props.focusedEdgeId
  const hoverNode = hoveredNodeId.value
  const hoverEdge = hoveredEdgeId.value
  const reducedMotion = prefersReducedMotion()
  const now = performance.now()

  const adjacentNodeIds = new Set()
  if (selectedArea !== null) {
    edgeEntries.forEach(({ edge }) => {
      if (edge.areaAId === selectedArea) adjacentNodeIds.add(edge.areaBId)
      if (edge.areaBId === selectedArea) adjacentNodeIds.add(edge.areaAId)
    })
  }

  nodeEntries.forEach((entry, id) => {
    const isSelected = id === selectedArea
    const isHovered = id === hoverNode
    const isNeighbor = adjacentNodeIds.has(id)

    let bodyColor = COLORS.houseBodyDefault
    let roofColor = COLORS.houseRoofDefault
    let windowColor = COLORS.houseWindowDefault
    let scale = 1
    let bodyEmissive = 0x000000
    let bodyEmissiveIntensity = 0
    let roofEmissive = 0x000000
    let roofEmissiveIntensity = 0
    let windowEmissiveIntensity = 0.45

    if (isSelected) {
      bodyColor = COLORS.houseBodySelected
      roofColor = COLORS.houseRoofSelected
      windowColor = COLORS.houseWindowSelected
      scale = 1.2
      bodyEmissive = COLORS.houseBodySelected
      bodyEmissiveIntensity = 0.16
      roofEmissive = COLORS.houseRoofSelected
      roofEmissiveIntensity = 0.35
      windowEmissiveIntensity = 0.95
    } else if (isHovered) {
      bodyColor = COLORS.houseBodyHovered
      roofColor = COLORS.houseRoofHovered
      scale = 1.14
      bodyEmissive = COLORS.houseBodyHovered
      bodyEmissiveIntensity = 0.12
      roofEmissive = COLORS.houseRoofHovered
      roofEmissiveIntensity = 0.28
      windowEmissiveIntensity = 0.75
    } else if (isNeighbor) {
      bodyColor = COLORS.houseBodyAdjacent
      roofColor = COLORS.houseRoofAdjacent
      scale = 1.08
      roofEmissive = COLORS.houseRoofAdjacent
      roofEmissiveIntensity = 0.18
      windowEmissiveIntensity = 0.62
    }

    entry.bodyMat.color.setHex(bodyColor)
    entry.bodyMat.emissive.setHex(bodyEmissive)
    entry.bodyMat.emissiveIntensity = bodyEmissiveIntensity

    entry.roofMat.color.setHex(roofColor)
    entry.roofMat.emissive.setHex(roofEmissive)
    entry.roofMat.emissiveIntensity = roofEmissiveIntensity

    entry.windowMat.color.setHex(windowColor)
    entry.windowMat.emissive.setHex(windowColor)
    entry.windowMat.emissiveIntensity = windowEmissiveIntensity

    entry.group.scale.setScalar(scale)

    entry.ring.visible = isSelected || isHovered
    if (entry.ring.visible) {
      entry.ring.material.color.setHex(isSelected ? COLORS.nodeSelected : COLORS.nodeHovered)
    }

    entry.labelEl.classList.toggle('is-selected', isSelected)
    entry.labelEl.classList.toggle('is-hovered', isHovered)
    entry.labelEl.classList.toggle('is-neighbor', isNeighbor && !isSelected)
  })

  edgeEntries.forEach((entry, id) => {
    const { edge, candidateLine, pipeMesh, glowMesh, badgeObj, badgeEl } = entry
    const stepInfo = visibleStepMap.get(id)
    const isVisibleInPlan = Boolean(stepInfo)
    const touchesSelectedArea =
      selectedArea !== null && (edge.areaAId === selectedArea || edge.areaBId === selectedArea)
    const isFocused = id === focusedEdge
    const isHovered = id === hoverEdge
    const isCostMatch = filteredSet !== null && filteredSet.has(id)
    const isLatestStep = id === latestStepId && isVisibleInPlan

    if (isVisibleInPlan && !entry.activeInPlan) {
      entry.activeInPlan = true
      entry.growStart = now
      entry.currentGrowth = reducedMotion || sequenceChanged ? (reducedMotion ? 1 : 0) : 0
    } else if (!isVisibleInPlan) {
      entry.activeInPlan = false
      entry.currentGrowth = 0
    }

    if (filteredSet !== null) {
      candidateLine.material.color.setHex(
        touchesSelectedArea ? COLORS.candidateHighlight : COLORS.candidateBase,
      )
      candidateLine.material.opacity = isCostMatch ? 0.5 : 0.07

      if (isCostMatch || isFocused || isHovered) {
        const pipeColor = isCostMatch ? COLORS.costHit : COLORS.edgeFocused
        pipeMesh.visible = true
        pipeMesh.material.color.setHex(pipeColor)
        pipeMesh.material.emissive.setHex(pipeColor)
        pipeMesh.material.emissiveIntensity = isFocused || isHovered ? 0.45 : 0.25
        pipeMesh.material.opacity = 1
        pipeMesh.scale.set(isFocused || isHovered ? 1.35 : 1.08, entry.length, isFocused || isHovered ? 1.35 : 1.08)

        glowMesh.visible = true
        glowMesh.material.color.setHex(pipeColor)
        glowMesh.material.opacity = isFocused || isHovered ? 0.34 : 0.2
        glowMesh.scale.set(1.2, entry.length, 1.2)

        badgeObj.visible = true
        badgeEl.className = 'scene-cost-badge is-cost-hit'
        if (isFocused || isHovered) {
          badgeEl.classList.add('is-emphasized')
        }
      } else if (isVisibleInPlan) {
        pipeMesh.visible = true
        pipeMesh.material.color.setHex(COLORS.candidateBase)
        pipeMesh.material.emissive.setHex(0x000000)
        pipeMesh.material.emissiveIntensity = 0
        pipeMesh.material.opacity = 0.16
        pipeMesh.scale.set(0.75, entry.length * entry.currentGrowth, 0.75)

        glowMesh.visible = false
        badgeObj.visible = false
      } else {
        pipeMesh.visible = false
        glowMesh.visible = false
        badgeObj.visible = false
      }
      return
    }

    if (touchesSelectedArea) {
      candidateLine.material.color.setHex(COLORS.candidateHighlight)
      candidateLine.material.opacity = 0.85
    } else {
      candidateLine.material.color.setHex(COLORS.candidateBase)
      candidateLine.material.opacity = selectedArea !== null ? 0.12 : 0.28
    }

    if (isVisibleInPlan) {
      let pipeColor = COLORS.primOrShared
      let badgeVariant = 'is-plan'
      let isDimmedDiffShared = false

      if (props.viewMode === 'diff') {
        if (stepInfo.diffType === 'prim-only') {
          pipeColor = COLORS.diffPrimOnly
          badgeVariant = 'is-prim-only'
        } else if (stepInfo.diffType === 'kruskal-only') {
          pipeColor = COLORS.diffKruskalOnly
          badgeVariant = 'is-kruskal-only'
        } else {
          pipeColor = COLORS.diffShared
          badgeVariant = 'is-shared'
          isDimmedDiffShared = props.diffOnly
        }
      }

      if (isFocused) {
        pipeColor = COLORS.edgeFocused
      }

      const emphasized = isFocused || isHovered || isLatestStep
      const radiusFactor = isDimmedDiffShared ? 0.75 : emphasized ? 1.38 : 1.02

      pipeMesh.visible = true
      pipeMesh.material.color.setHex(pipeColor)
      pipeMesh.material.emissive.setHex(pipeColor)
      pipeMesh.material.emissiveIntensity = isDimmedDiffShared ? 0.04 : emphasized ? 0.42 : 0.2
      pipeMesh.material.opacity = isDimmedDiffShared ? 0.2 : 1
      pipeMesh.scale.set(radiusFactor, entry.length * entry.currentGrowth, radiusFactor)

      glowMesh.visible = !isDimmedDiffShared
      if (glowMesh.visible) {
        glowMesh.material.color.setHex(pipeColor)
        glowMesh.material.opacity = emphasized ? 0.34 : 0.18
        glowMesh.scale.set(emphasized ? 1.3 : 1, entry.length * entry.currentGrowth, emphasized ? 1.3 : 1)
      }

      badgeObj.visible = !isDimmedDiffShared || isFocused || isHovered
      if (badgeObj.visible) {
        badgeEl.className = `scene-cost-badge ${badgeVariant}`
        if (emphasized) {
          badgeEl.classList.add('is-emphasized')
        }
      }
    } else if (isFocused || isHovered) {
      pipeMesh.visible = true
      pipeMesh.material.color.setHex(isFocused ? COLORS.edgeFocused : COLORS.candidateHighlight)
      pipeMesh.material.emissive.setHex(isFocused ? COLORS.edgeFocused : COLORS.candidateHighlight)
      pipeMesh.material.emissiveIntensity = 0.3
      pipeMesh.material.opacity = 0.85
      pipeMesh.scale.set(0.85, entry.length, 0.85)

      glowMesh.visible = true
      glowMesh.material.color.setHex(isFocused ? COLORS.edgeFocused : COLORS.candidateHighlight)
      glowMesh.material.opacity = 0.22
      glowMesh.scale.set(1, entry.length, 1)

      badgeObj.visible = true
      badgeEl.className = 'scene-cost-badge is-emphasized'
    } else {
      pipeMesh.visible = false
      glowMesh.visible = false
      badgeObj.visible = false
    }
  })
}

function hitTest(clientX, clientY) {
  if (!renderer || !camera || !raycaster || !pointer) return null
  const rect = renderer.domElement.getBoundingClientRect()
  if (!rect.width || !rect.height) return null

  pointer.set(
    ((clientX - rect.left) / rect.width) * 2 - 1,
    -((clientY - rect.top) / rect.height) * 2 + 1,
  )
  raycaster.setFromCamera(pointer, camera)

  const nodeHits = raycaster.intersectObjects(nodeHitMeshes, false)
  if (nodeHits.length) {
    return { kind: 'node', id: nodeHits[0].object.userData.id, rect }
  }

  const edgeHits = raycaster.intersectObjects(edgeHitMeshes, false)
  if (edgeHits.length) {
    return { kind: 'edge', id: edgeHits[0].object.userData.id, rect }
  }

  return { kind: null, id: null, rect }
}

function onPointerDown(e) {
  pointerIsDown = true
  downX = e.clientX
  downY = e.clientY
}

function onPointerMove(e) {
  if (pointerIsDown) {
    if (Math.hypot(e.clientX - downX, e.clientY - downY) > 4) {
      if (hoveredNodeId.value !== null || hoveredEdgeId.value !== null) {
        hoveredNodeId.value = null
        hoveredEdgeId.value = null
      }
      return
    }
  }

  const hit = hitTest(e.clientX, e.clientY)
  if (!hit) return

  if (hit.kind === 'node') {
    hoveredNodeId.value = hit.id
    hoveredEdgeId.value = null
    tooltipPos.value = clampTooltipPosition(
      e.clientX - hit.rect.left + 14,
      e.clientY - hit.rect.top - 12,
      hit.rect.width,
      hit.rect.height,
    )
    renderer.domElement.style.cursor = 'pointer'
  } else if (hit.kind === 'edge') {
    hoveredNodeId.value = null
    hoveredEdgeId.value = hit.id
    tooltipPos.value = clampTooltipPosition(
      e.clientX - hit.rect.left + 14,
      e.clientY - hit.rect.top - 12,
      hit.rect.width,
      hit.rect.height,
    )
    renderer.domElement.style.cursor = 'pointer'
  } else {
    hoveredNodeId.value = null
    hoveredEdgeId.value = null
    renderer.domElement.style.cursor = 'grab'
  }
}

function onPointerUp(e) {
  const moved = Math.hypot(e.clientX - downX, e.clientY - downY)
  pointerIsDown = false
  if (moved > 5) return

  const hit = hitTest(e.clientX, e.clientY)
  if (!hit) return

  if (hit.kind === 'node') {
    emit('select-area', hit.id)
  } else if (hit.kind === 'edge') {
    emit('select-edge', hit.id)
  }
}

function onPointerLeave() {
  pointerIsDown = false
  hoveredNodeId.value = null
  hoveredEdgeId.value = null
  if (renderer?.domElement) {
    renderer.domElement.style.cursor = 'grab'
  }
}

const tooltipInfo = computed(() => {
  if (hoveredNodeId.value !== null) {
    const entry = nodeEntries.get(hoveredNodeId.value)
    if (!entry) return null
    let planLinkCount = 0
    edgeEntries.forEach(({ edge }) => {
      if (edge.areaAId !== entry.area.id && edge.areaBId !== entry.area.id) return
      const inCurrentPlan =
        props.viewMode === 'kruskal'
          ? kruskalSet.value.has(edge.id)
          : props.viewMode === 'diff'
            ? primSet.value.has(edge.id) || kruskalSet.value.has(edge.id)
            : primSet.value.has(edge.id)
      if (inCurrentPlan) planLinkCount += 1
    })
    return {
      kind: 'node',
      title: entry.area.name,
      subtitle: `居民区 #${entry.area.id}`,
      lines: [
        `相连候选管道：${entry.adjacentTotal} 条`,
        `当前视图接入：${planLinkCount} 条`,
      ],
    }
  }

  if (hoveredEdgeId.value !== null) {
    const entry = edgeEntries.get(hoveredEdgeId.value)
    if (!entry) return null
    const { edge } = entry
    const nameA = areaMap.value.get(edge.areaAId)?.name || `居民区 ${edge.areaAId}`
    const nameB = areaMap.value.get(edge.areaBId)?.name || `居民区 ${edge.areaBId}`
    const inPrim = primSet.value.has(edge.id)
    const inKruskal = kruskalSet.value.has(edge.id)

    let statusText = '候选管道（未入选）'
    if (inPrim && inKruskal) {
      statusText = 'Prim & Kruskal 共同选中'
    } else if (inPrim) {
      statusText = '仅 Prim 选中'
    } else if (inKruskal) {
      statusText = '仅 Kruskal 选中'
    }

    const lines = [`敷设代价：${formatCost(edge.cost)}`, `方案状态：${statusText}`]
    if (props.filteredEdgeIds !== null && props.filteredEdgeIds.includes(edge.id)) {
      lines.push('代价筛选：命中区间')
    }

    return {
      kind: 'edge',
      title: `${nameA} — ${nameB}`,
      subtitle: `管道 #${edge.id}`,
      lines,
    }
  }

  return null
})

function reset() {
  if (camera && controls) {
    camera.position.set(0, 15.5, 9.2)
    controls.target.set(0, 0, 0)
    controls.update()
  }
}

defineExpose({ reset })

onMounted(() => {
  try {
    renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
    renderer.setClearColor(0x000000, 0)
    renderer.domElement.tabIndex = 0
    renderer.domElement.setAttribute('aria-label', '可拖动旋转的三维管道网络图')
    renderer.domElement.style.cursor = 'grab'
    host.value.appendChild(renderer.domElement)

    labelRenderer = new CSS2DRenderer()
    labelRenderer.domElement.className = 'scene-label-layer'
    host.value.appendChild(labelRenderer.domElement)

    scene = new THREE.Scene()
    camera = new THREE.PerspectiveCamera(42, 1, 0.1, 120)
    camera.position.set(0, 15.5, 9.2)

    controls = new OrbitControls(camera, renderer.domElement)
    controls.enableDamping = true
    controls.dampingFactor = 0.08
    controls.minDistance = 7
    controls.maxDistance = 32
    controls.maxPolarAngle = Math.PI / 2.08

    scene.add(new THREE.AmbientLight(0xcbe2ff, 0.7))
    scene.add(new THREE.HemisphereLight(0xdbeafe, 0x091624, 1.35))
    const dirLight = new THREE.DirectionalLight(0xfff1e0, 1.0)
    dirLight.position.set(9, 18, 11)
    scene.add(dirLight)

    createGround()

    raycaster = new THREE.Raycaster()
    pointer = new THREE.Vector2()

    renderer.domElement.addEventListener('pointerdown', onPointerDown)
    renderer.domElement.addEventListener('pointermove', onPointerMove)
    renderer.domElement.addEventListener('pointerup', onPointerUp)
    renderer.domElement.addEventListener('pointerleave', onPointerLeave)

    resizeObserver = new ResizeObserver(() => {
      const width = host.value?.clientWidth
      const height = host.value?.clientHeight
      if (!width || !height) return
      renderer.setSize(width, height)
      labelRenderer.setSize(width, height)
      camera.aspect = width / height
      camera.updateProjectionMatrix()
    })
    resizeObserver.observe(host.value)

    buildTopology()

    const animate = () => {
      animFrame = requestAnimationFrame(animate)
      controls.update()

      const now = performance.now()
      const reduced = prefersReducedMotion()
      edgeEntries.forEach((entry) => {
        if (!entry.activeInPlan || entry.currentGrowth >= 1) return
        const progress = reduced
          ? 1
          : THREE.MathUtils.clamp((now - entry.growStart) / 260, 0, 1)
        entry.currentGrowth = progress
        if (entry.pipeMesh.visible) {
          entry.pipeMesh.scale.y = entry.length * progress
        }
        if (entry.glowMesh.visible) {
          entry.glowMesh.scale.y = entry.length * progress
        }
      })

      renderer.render(scene, camera)
      labelRenderer.render(scene, camera)
    }

    animate()
  } catch {
    emit('unavailable')
  }
})

watch(() => [props.areas, props.edges], buildTopology, { deep: false })

watch(
  () => [
    props.viewMode,
    props.primEdgeIds,
    props.kruskalEdgeIds,
    props.activeSteps,
    props.visibleStepCount,
    props.diffOnly,
    props.selectedAreaId,
    props.focusedEdgeId,
    props.filteredEdgeIds,
    hoveredNodeId.value,
    hoveredEdgeId.value,
  ],
  applyVisualState,
  { deep: false },
)

onBeforeUnmount(() => {
  cancelAnimationFrame(animFrame)
  resizeObserver?.disconnect()
  if (renderer?.domElement) {
    renderer.domElement.removeEventListener('pointerdown', onPointerDown)
    renderer.domElement.removeEventListener('pointermove', onPointerMove)
    renderer.domElement.removeEventListener('pointerup', onPointerUp)
    renderer.domElement.removeEventListener('pointerleave', onPointerLeave)
  }
  clearLabelListeners()
  disposeGroup(topologyGroup)
  disposeGroup(groundGroup)
  controls?.dispose()
  if (renderer?.domElement?.parentNode) {
    renderer.domElement.parentNode.removeChild(renderer.domElement)
  }
  if (labelRenderer?.domElement?.parentNode) {
    labelRenderer.domElement.parentNode.removeChild(labelRenderer.domElement)
  }
  renderer?.dispose()
})
</script>

<template>
  <div ref="host" class="network-scene">
    <div
      v-if="tooltipInfo"
      class="scene-tooltip"
      :style="{ left: `${tooltipPos.x}px`, top: `${tooltipPos.y}px` }"
      role="status"
    >
      <div class="scene-tooltip-head">
        <strong>{{ tooltipInfo.title }}</strong>
        <span>{{ tooltipInfo.subtitle }}</span>
      </div>
      <div v-for="(line, idx) in tooltipInfo.lines" :key="idx" class="scene-tooltip-line">
        {{ line }}
      </div>
    </div>
  </div>
</template>
