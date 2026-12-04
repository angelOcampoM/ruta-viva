// La API se llama por la ruta del proxy (ej. /rutaviva-api), nunca por IP ni DNS.
// En la EC2 llega desde el .env como VITE_API_URL; en local es /api (ver vite.config.js).
export const API_URL = import.meta.env.VITE_API_URL || '/api'
export const ES_PROD = import.meta.env.VITE_AMBIENTE === 'prod'

// Prod, test y la otra app viven en el mismo dominio: la clave lleva la ruta para no mezclarse
const CLAVE_SESION = `sesion:${import.meta.env.BASE_URL}`
const CLAVE_PENDIENTES = `reportes-pendientes:${import.meta.env.BASE_URL}`

const leer = (clave) => {
  try {
    return JSON.parse(localStorage.getItem(clave))
  } catch {
    return null
  }
}

export const sesion = {
  leer: () => leer(CLAVE_SESION),
  guardar: (s) => localStorage.setItem(CLAVE_SESION, JSON.stringify(s)),
  borrar: () => {
    localStorage.removeItem(CLAVE_SESION)
    localStorage.removeItem(CLAVE_PENDIENTES)
  },
}

/** Avisa a la app si el servidor respondio de verdad (navigator.onLine falla con wifi sin internet). */
const avisarRed = (hay) => window.dispatchEvent(new CustomEvent('rv-red', { detail: hay }))

export class SinConexion extends Error {}

async function pedir(url, { metodo = 'GET', cuerpo } = {}) {
  const token = sesion.leer()?.token
  let resp
  try {
    resp = await fetch(API_URL + url, {
      method: metodo,
      headers: {
        ...(cuerpo && { 'Content-Type': 'application/json' }),
        ...(token && { Authorization: `Bearer ${token}` }),
      },
      body: cuerpo && JSON.stringify(cuerpo),
    })
  } catch {
    avisarRed(false)
    throw new SinConexion('No hay conexión con el servidor')
  }
  avisarRed(!resp.headers.has('X-Guardada'))
  const json = await resp.json().catch(() => null)
  if (!resp.ok) {
    if (resp.status === 401 && token) window.dispatchEvent(new Event('rv-sesion-vencida'))
    throw new Error(json?.message || `Error ${resp.status}`)
  }
  return json?.data
}

const post = (url, cuerpo) => pedir(url, { metodo: 'POST', cuerpo })
const put = (url, cuerpo) => pedir(url, { metodo: 'PUT', cuerpo })
const borrar = (url) => pedir(url, { metodo: 'DELETE' })

export const api = {
  login: (datos) => post('/auth/login', datos),
  registro: (datos) => post('/auth/registro', datos),
  yo: () => pedir('/auth/yo'),

  rutas: () => pedir('/rutas'),
  ruta: (id) => pedir(`/rutas/${id}`),
  unidades: (id) => pedir(`/rutas/${id}/unidades`),
  reportes: (id) => pedir(`/rutas/${id}/reportes`),
  eta: (paradaId) => pedir(`/paradas/${paradaId}/eta`),
  enviarPosicion: (pos) => post('/posiciones', pos),
  salir: (unidadId) => borrar(`/posiciones/${encodeURIComponent(unidadId)}`),
  reportar: (reporte) => post('/reportes', reporte),

  admin: {
    crearRuta: (r) => post('/admin/rutas', r),
    editarRuta: (id, r) => put(`/admin/rutas/${id}`, r),
    borrarRuta: (id) => borrar(`/admin/rutas/${id}`),
    crearParada: (p) => post('/admin/paradas', p),
    editarParada: (id, p) => put(`/admin/paradas/${id}`, p),
    borrarParada: (id) => borrar(`/admin/paradas/${id}`),
    usuarios: () => pedir('/admin/usuarios'),
    crearUsuario: (u) => post('/admin/usuarios', u),
    editarUsuario: (id, u) => put(`/admin/usuarios/${id}`, u),
    borrarUsuario: (id) => borrar(`/admin/usuarios/${id}`),
    reportes: () => pedir('/admin/reportes'),
    borrarReporte: (id) => borrar(`/admin/reportes/${id}`),
  },
}

/** Reportes hechos sin internet: se guardan y se mandan al volver la conexion. */
export const pendientes = {
  agregar: (reporte) =>
    localStorage.setItem(CLAVE_PENDIENTES, JSON.stringify([...(leer(CLAVE_PENDIENTES) ?? []), reporte])),
  async enviar() {
    const lista = leer(CLAVE_PENDIENTES) ?? []
    let enviados = 0
    while (lista.length) {
      try {
        await api.reportar(lista[0])
        enviados++
      } catch (e) {
        if (e instanceof SinConexion) break // se reintenta despues; un reporte invalido se descarta
      }
      lista.shift()
      localStorage.setItem(CLAVE_PENDIENTES, JSON.stringify(lista))
    }
    return enviados
  },
}

export function nuevoId() {
  if (window.crypto?.randomUUID) return window.crypto.randomUUID()
  return 'u-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 10)
}
