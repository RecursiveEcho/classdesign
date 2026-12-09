export async function request(path, options) {
  let response
  try {
    response = await fetch(path, options)
  } catch {
    throw new Error('无法连接服务器，请检查后端是否启动。')
  }

  let body
  try {
    body = await response.json()
  } catch {
    throw new Error('无法连接服务器，请检查后端是否启动。')
  }

  if (!response.ok || body.code !== 'OK') {
    throw new Error(body.message || '请求失败，请稍后重试。')
  }

  return body.data
}

export function fetchAreas() {
  return request('/api/v1/areas')
}

export function fetchEdges() {
  return request('/api/v1/edges')
}

export function fetchEdgesByCost(min, max) {
  const params = new URLSearchParams({ min, max })
  return request(`/api/v1/edges/by-cost?${params}`)
}

export function compareMst() {
  return request('/api/v1/mst/compare', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      firstAlgorithm: 'Prim',
      secondAlgorithm: 'Kruskal',
    }),
  })
}
