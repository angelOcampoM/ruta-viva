// Todas las llamadas van a /api relativo: nginx las pasa a ruta-api.
// Asi no hay que cambiar la IP en el codigo nunca mas.

async function pedir(url, opciones = {}) {
  const resp = await fetch(url, {
    headers: { 'Content-Type': 'application/json' },
    ...opciones,
  })
  const cuerpo = await resp.json().catch(() => null)
  if (!resp.ok) {
    throw new Error(cuerpo?.message || `Error ${resp.status}`)
  }
  return cuerpo?.data
}

export const api = {
  rutas: () => pedir('/api/rutas'),
  ruta: (id) => pedir(`/api/rutas/${id}`),
  unidades: (id) => pedir(`/api/rutas/${id}/unidades`),
  reportes: (id) => pedir(`/api/rutas/${id}/reportes`),
  eta: (paradaId) => pedir(`/api/paradas/${paradaId}/eta`),
  enviarPosicion: (pos) => pedir('/api/posiciones', { method: 'POST', body: JSON.stringify(pos) }),
  salir: (unidadId) => pedir(`/api/posiciones/${encodeURIComponent(unidadId)}`, { method: 'DELETE' }),
  reportar: (reporte) => pedir('/api/reportes', { method: 'POST', body: JSON.stringify(reporte) }),
}

export function nuevoId() {
  if (window.crypto?.randomUUID) return window.crypto.randomUUID()
  return 'u-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 10)
}
