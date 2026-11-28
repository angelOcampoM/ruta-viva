import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { CircleMarker, MapContainer, Marker, Polyline, Popup, TileLayer, useMap } from 'react-leaflet'
import L from 'leaflet'
import { api, nuevoId } from './api.js'
import { caminante } from './geo.js'
import { useTiempoReal } from './useTiempoReal.js'

const CENTRO_CUERNAVACA = [18.9186, -99.2342]
const INTERVALO_GPS_MS = 5000
const INTERVALO_SIMULADOR_MS = 2000
const VIDA_UNIDAD_MS = 35000

const TIPOS_REPORTE = [
  { tipo: 'LLENA', texto: 'Va llena', clase: 'llena' },
  { tipo: 'NO_PASO', texto: 'No pasó', clase: 'nopaso' },
  { tipo: 'DESVIO', texto: 'Desvío', clase: 'desvio' },
]

function iconoUnidad(color, propia) {
  return L.divIcon({
    className: '',
    html: `<div class="unidad ${propia ? 'propia' : ''}" style="--c:${color}"><span>${propia ? 'Tú' : ''}</span></div>`,
    iconSize: [30, 30],
    iconAnchor: [15, 15],
  })
}

function iconoReporte(clase) {
  const letra = { llena: 'L', nopaso: '!', desvio: 'D' }[clase]
  return L.divIcon({
    className: '',
    html: `<div class="reporte-pin ${clase}">${letra}</div>`,
    iconSize: [24, 24],
    iconAnchor: [12, 12],
  })
}

function hace(iso) {
  const min = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 60000))
  return min === 0 ? 'ahora' : `hace ${min} min`
}

/** Centra el mapa en la ruta cada vez que cambia. */
function AjustarVista({ trazo }) {
  const map = useMap()
  useEffect(() => {
    if (trazo?.length > 1) {
      // En celular el panel tapa la parte de abajo: dejamos espacio para que la ruta se vea completa
      const movil = window.innerWidth < 720
      map.fitBounds(trazo.map((p) => [p.lat, p.lng]), {
        paddingTopLeft: movil ? [40, 40] : [420, 40],
        paddingBottomRight: movil ? [40, 380] : [40, 40],
      })
    }
  }, [trazo, map])
  return null
}

function PopupParada({ parada }) {
  const [eta, setEta] = useState(null)
  const [cargando, setCargando] = useState(false)

  const consultar = useCallback(async () => {
    setCargando(true)
    try {
      setEta(await api.eta(parada.id))
    } catch {
      setEta({ error: true })
    } finally {
      setCargando(false)
    }
  }, [parada.id])

  return (
    <Popup eventHandlers={{ add: consultar }}>
      <div className="popup-parada">
        <strong>{parada.nombre}</strong>
        {cargando && <p>Calculando…</p>}
        {!cargando && eta?.error && <p>No se pudo calcular.</p>}
        {!cargando && eta && !eta.error && (
          eta.minutos == null ? (
            <p>Sin unidades en camino ahora.</p>
          ) : (
            <p>
              Próxima unidad en <b>~{eta.minutos} min</b>
              <br />
              <small>{(eta.distanciaMetros / 1000).toFixed(1)} km sobre la ruta</small>
            </p>
          )
        )}
        <button className="link" onClick={consultar}>Actualizar</button>
      </div>
    </Popup>
  )
}

export default function App() {
  const [rutas, setRutas] = useState([])
  const [rutaId, setRutaId] = useState(null)
  const [detalle, setDetalle] = useState(null)
  const [unidades, setUnidades] = useState({})
  const [reportes, setReportes] = useState([])
  const [mensaje, setMensaje] = useState(null)
  const [compartiendo, setCompartiendo] = useState(false)
  const [simuladas, setSimuladas] = useState(0)
  const [panelAbierto, setPanelAbierto] = useState(true)

  const mapaRef = useRef(null)
  const miId = useRef(nuevoId())
  const gps = useRef({ watch: null, timer: null, ultima: null })
  const simuladores = useRef([])

  const ruta = useMemo(() => rutas.find((r) => r.id === rutaId), [rutas, rutaId])

  const timerAviso = useRef(null)
  const avisar = useCallback((texto) => {
    setMensaje(texto)
    window.clearTimeout(timerAviso.current)
    timerAviso.current = window.setTimeout(() => setMensaje(null), 4000)
  }, [])

  // Cargar la lista de rutas al inicio
  useEffect(() => {
    api.rutas()
      .then((lista) => {
        setRutas(lista)
        if (lista.length) setRutaId(lista[0].id)
      })
      .catch(() => avisar('No se pudo conectar con la API'))
  }, [avisar])

  // Al cambiar de ruta: trazo, paradas, unidades y reportes
  useEffect(() => {
    if (!rutaId) return
    let vivo = true
    setDetalle(null)
    setUnidades({})
    setReportes([])
    api.ruta(rutaId).then((d) => vivo && setDetalle(d)).catch(() => avisar('No se pudo cargar la ruta'))

    const refrescar = () => {
      api.unidades(rutaId)
        .then((lista) => vivo && setUnidades(Object.fromEntries(lista.map((u) => [u.unidadId, u]))))
        .catch(() => {})
      api.reportes(rutaId).then((lista) => vivo && setReportes(lista)).catch(() => {})
    }
    refrescar()
    const timer = window.setInterval(refrescar, 5000)
    return () => {
      vivo = false
      window.clearInterval(timer)
    }
  }, [rutaId, avisar])

  // Quitar unidades que dejaron de reportar (igual que el TTL de Redis)
  useEffect(() => {
    const timer = window.setInterval(() => {
      setUnidades((prev) => {
        const ahora = Date.now()
        const vivas = Object.entries(prev).filter(([, u]) => ahora - u.ts < VIDA_UNIDAD_MS)
        return vivas.length === Object.keys(prev).length ? prev : Object.fromEntries(vivas)
      })
    }, 5000)
    return () => window.clearInterval(timer)
  }, [])

  const enVivo = useTiempoReal(rutaId, {
    onUnidad: (u) => setUnidades((prev) => ({ ...prev, [u.unidadId]: u })),
    onReporte: (r) => setReportes((prev) => (prev.some((x) => x.id === r.id) ? prev : [r, ...prev])),
  })

  // ---------- Compartir mi ubicación ----------
  const dejarDeCompartir = useCallback(() => {
    const g = gps.current
    if (g.timer == null) return
    if (g.watch != null) navigator.geolocation.clearWatch(g.watch)
    window.clearInterval(g.timer)
    gps.current = { watch: null, timer: null, ultima: null }
    setCompartiendo(false)
    api.salir(miId.current).catch(() => {})
  }, [])

  const compartir = useCallback(() => {
    if (!window.isSecureContext) {
      avisar('La ubicación solo funciona con HTTPS')
      return
    }
    if (!navigator.geolocation) {
      avisar('Este navegador no tiene GPS')
      return
    }
    const g = gps.current
    const enviar = () => {
      if (g.ultima) api.enviarPosicion({ unidadId: miId.current, rutaId, ...g.ultima }).catch(() => {})
    }
    g.watch = navigator.geolocation.watchPosition(
      (pos) => {
        const primera = !g.ultima
        g.ultima = { lat: pos.coords.latitude, lng: pos.coords.longitude }
        // La primera posicion se manda de inmediato para que la unidad aparezca
        // sin esperar los 5 s del intervalo
        if (primera) {
          enviar()
          avisar('Compartiendo tu ubicación cada 5 s')
        }
      },
      (err) => {
        avisar(err.code === 1 ? 'Diste "no permitir" a la ubicación' : 'No se pudo leer el GPS')
        dejarDeCompartir()
      },
      { enableHighAccuracy: true, maximumAge: 3000, timeout: 15000 },
    )
    g.timer = window.setInterval(enviar, INTERVALO_GPS_MS)
    setCompartiendo(true)
    avisar('Buscando tu ubicación…')
  }, [rutaId, avisar, dejarDeCompartir])

  // Si cambias de ruta mientras compartes, se detiene para no mezclar rutas
  useEffect(() => () => dejarDeCompartir(), [rutaId, dejarDeCompartir])

  // ---------- Simulador para la demo ----------
  const detenerSimulacion = useCallback(() => {
    simuladores.current.forEach((s) => {
      window.clearInterval(s.timer)
      api.salir(s.id).catch(() => {})
    })
    simuladores.current = []
    setSimuladas(0)
  }, [])

  const simular = useCallback(() => {
    if (!detalle?.trazo?.length) return
    const id = 'sim-' + nuevoId()
    const kmh = 20 + Math.random() * 15
    const avanzar = caminante(detalle.trazo, kmh)
    // Cada unidad simulada arranca en un punto distinto de la ruta
    avanzar(Math.random() * 600)
    const rutaSim = detalle.id
    const timer = window.setInterval(() => {
      api.enviarPosicion({ unidadId: id, rutaId: rutaSim, ...avanzar(INTERVALO_SIMULADOR_MS / 1000) }).catch(() => {})
    }, INTERVALO_SIMULADOR_MS)
    simuladores.current.push({ id, timer })
    setSimuladas(simuladores.current.length)
  }, [detalle])

  useEffect(() => () => detenerSimulacion(), [rutaId, detenerSimulacion])

  // ---------- Reportes ----------
  const reportar = useCallback(
    (tipo) => {
      const enviar = (lat, lng) =>
        api.reportar({ rutaId, tipo, lat, lng })
          .then(() => avisar('Reporte enviado, gracias'))
          .catch((e) => avisar(e.message))

      const centro = () => {
        const c = mapaRef.current?.getCenter()
        enviar(c?.lat ?? CENTRO_CUERNAVACA[0], c?.lng ?? CENTRO_CUERNAVACA[1])
      }
      if (gps.current.ultima) return enviar(gps.current.ultima.lat, gps.current.ultima.lng)
      if (window.isSecureContext && navigator.geolocation) {
        navigator.geolocation.getCurrentPosition(
          (pos) => enviar(pos.coords.latitude, pos.coords.longitude),
          centro,
          { timeout: 5000, maximumAge: 30000 },
        )
      } else {
        centro()
      }
    },
    [rutaId, avisar],
  )

  const listaUnidades = Object.values(unidades)
  const color = ruta?.color ?? '#14213d'

  return (
    <div className="app" style={{ '--ruta': color }}>
      <header className="barra">
        <div className="marca">
          <img src="/bus.svg" alt="" width="28" height="28" />
          <span>Ruta Viva</span>
        </div>
        <div className={`estado ${enVivo ? 'on' : ''}`} title={enVivo ? 'WebSocket conectado' : 'Actualizando cada 5 s'}>
          <i /> {enVivo ? 'En vivo' : 'Cada 5 s'}
        </div>
      </header>

      <nav className="chips" aria-label="Rutas">
        {rutas.map((r) => (
          <button
            key={r.id}
            className={`chip ${r.id === rutaId ? 'activa' : ''}`}
            style={{ '--c': r.color }}
            onClick={() => setRutaId(r.id)}
          >
            <i /> {r.nombre}
          </button>
        ))}
      </nav>

      <MapContainer ref={mapaRef} center={CENTRO_CUERNAVACA} zoom={13} className="mapa" zoomControl={false}>
        <TileLayer
          attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
          url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        />
        {detalle && (
          <>
            <AjustarVista trazo={detalle.trazo} />
            <Polyline positions={detalle.trazo.map((p) => [p.lat, p.lng])} pathOptions={{ color, weight: 6, opacity: 0.85 }} />
            {detalle.paradas.map((p) => (
              <CircleMarker
                key={p.id}
                center={[p.lat, p.lng]}
                radius={8}
                pathOptions={{ color, fillColor: '#fff', fillOpacity: 1, weight: 3 }}
              >
                <PopupParada parada={p} />
              </CircleMarker>
            ))}
          </>
        )}
        {listaUnidades.map((u) => (
          <Marker key={u.unidadId} position={[u.lat, u.lng]} icon={iconoUnidad(color, u.unidadId === miId.current)}>
            <Popup>
              {u.unidadId === miId.current ? 'Tú' : u.unidadId.startsWith('sim-') ? 'Unidad simulada' : 'Pasajero a bordo'}
              <br />
              {Math.round(u.velocidad)} km/h
            </Popup>
          </Marker>
        ))}
        {reportes.map((r) => {
          const t = TIPOS_REPORTE.find((x) => x.tipo === r.tipo)
          return (
            <Marker key={`r${r.id}`} position={[r.lat, r.lng]} icon={iconoReporte(t.clase)}>
              <Popup>{t.texto} · {hace(r.creadoEn)}</Popup>
            </Marker>
          )
        })}
      </MapContainer>

      {mensaje && <div className="aviso" role="status">{mensaje}</div>}

      <section className={`panel ${panelAbierto ? '' : 'cerrado'}`}>
        <button className="asa" onClick={() => setPanelAbierto((v) => !v)} aria-label="Mostrar u ocultar panel" />
        <div className="panel-cabeza">
          <div>
            <h1>{ruta?.nombre ?? 'Cargando rutas…'}</h1>
            {ruta && (
              <p className="meta">
                ${Number(ruta.tarifa).toFixed(2)} · {listaUnidades.length}{' '}
                {listaUnidades.length === 1 ? 'unidad activa' : 'unidades activas'}
              </p>
            )}
          </div>
        </div>

        <button className={`principal ${compartiendo ? 'activo' : ''}`} onClick={compartiendo ? dejarDeCompartir : compartir} disabled={!ruta}>
          {compartiendo ? 'Ya me bajé' : 'Voy en esta ruta'}
        </button>
        <p className="nota">Toca una parada para ver cuánto falta.</p>

        <div className="reportar">
          {TIPOS_REPORTE.map((t) => (
            <button key={t.tipo} className={`rep ${t.clase}`} onClick={() => reportar(t.tipo)} disabled={!ruta}>
              {t.texto}
            </button>
          ))}
        </div>

        {reportes.length > 0 && (
          <ul className="lista-reportes">
            {reportes.slice(0, 4).map((r) => {
              const t = TIPOS_REPORTE.find((x) => x.tipo === r.tipo)
              return (
                <li key={r.id}>
                  <span className={`punto ${t.clase}`} /> {t.texto} <time>{hace(r.creadoEn)}</time>
                </li>
              )
            })}
          </ul>
        )}

        <div className="demo">
          <span>Demo</span>
          <button className="link" onClick={simular} disabled={!detalle}>+ Simular unidad</button>
          {simuladas > 0 && (
            <button className="link" onClick={detenerSimulacion}>Detener {simuladas}</button>
          )}
        </div>
      </section>
    </div>
  )
}
