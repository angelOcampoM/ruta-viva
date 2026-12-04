// Service worker de Ruta Viva. Su alcance (scope) es la carpeta donde vive: /rutaviva/
// - La app: se guarda al instalar, para abrir sin internet.
// - La API (solo rutas, unidades y reportes): primero la red; sin red, lo ultimo guardado.
// - Los mosaicos del mapa: primero el cache, para poder ver las zonas ya visitadas.
const ALCANCE = new URL(self.registration.scope).pathname
const API = new URL(self.location.href).searchParams.get('api')
// Prod, test y la otra app comparten dominio: cada una usa sus propios caches
const CACHE_APP = `app-v1:${ALCANCE}`
const CACHE_DATOS = `datos:${ALCANCE}`
const CACHE_MAPA = `mapa:${ALCANCE}`
const MAX_MOSAICOS = 400

self.addEventListener('install', (e) => {
  e.waitUntil(
    (async () => {
      const cache = await caches.open(CACHE_APP)
      const inicio = await fetch(ALCANCE, { cache: 'reload' })
      const html = await inicio.clone().text()
      await cache.put(ALCANCE, inicio)
      // Los nombres de JS y CSS cambian en cada build: se leen del index
      const archivos = [...html.matchAll(/(?:src|href)="([^"]+)"/g)].map((m) => m[1])
      await cache.addAll([...new Set(archivos)])
      await self.skipWaiting()
    })(),
  )
})

self.addEventListener('activate', (e) => {
  e.waitUntil(
    (async () => {
      const nombres = await caches.keys()
      const viejos = nombres.filter((n) => n.startsWith('app-') && n.endsWith(`:${ALCANCE}`) && n !== CACHE_APP)
      await Promise.all(viejos.map((n) => caches.delete(n)))
      await self.clients.claim()
    })(),
  )
})

self.addEventListener('fetch', (e) => {
  const { request } = e
  if (request.method !== 'GET') return
  const url = new URL(request.url)

  if (url.hostname.endsWith('tile.openstreetmap.org')) {
    e.respondWith(mosaico(request))
  } else if (url.origin !== self.location.origin) {
    return
  } else if (url.pathname.startsWith(`${API}/rutas`)) {
    e.respondWith(primeroRed(request, CACHE_DATOS, request).then(marcarSiEsGuardada))
  } else if (request.mode === 'navigate' && url.pathname.startsWith(ALCANCE)) {
    e.respondWith(primeroRed(request, CACHE_APP, ALCANCE).then((r) => r.resp))
  } else if (url.pathname.startsWith(ALCANCE)) {
    e.respondWith(primeroCache(request, CACHE_APP))
  }
})

async function primeroRed(request, nombre, clave) {
  const cache = await caches.open(nombre)
  try {
    const resp = await fetch(request)
    if (resp.ok) await cache.put(clave, resp.clone())
    return { resp, guardada: false }
  } catch (error) {
    const guardada = await cache.match(clave, { ignoreVary: true })
    if (guardada) return { resp: guardada, guardada: true }
    throw error
  }
}

/** La app necesita distinguir datos guardados de datos frescos para avisar "sin conexion". */
function marcarSiEsGuardada({ resp, guardada }) {
  if (!guardada) return resp
  const headers = new Headers(resp.headers)
  headers.set('X-Guardada', '1')
  return new Response(resp.body, { status: resp.status, headers })
}

async function primeroCache(request, nombre) {
  const cache = await caches.open(nombre)
  const guardada = await cache.match(request, { ignoreVary: true })
  if (guardada) return guardada
  const resp = await fetch(request)
  if (resp.ok) await cache.put(request, resp.clone())
  return resp
}

async function mosaico(request) {
  const resp = await primeroCache(request, CACHE_MAPA)
  const cache = await caches.open(CACHE_MAPA)
  const claves = await cache.keys()
  // Las claves salen en orden de llegada: se borran los mosaicos mas viejos
  await Promise.all(claves.slice(0, Math.max(0, claves.length - MAX_MOSAICOS)).map((k) => cache.delete(k)))
  return resp
}
