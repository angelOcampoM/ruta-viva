import { useCallback, useEffect, useState } from 'react'
import { CircleMarker, MapContainer, Polyline, TileLayer, Tooltip, useMap, useMapEvents } from 'react-leaflet'
import { api } from '../api.js'

const CENTRO_CUERNAVACA = [18.9186, -99.2342]
const NUEVA = { nombre: '', color: '#e4572e', tarifa: '13.00' }

export default function Rutas({ hacer }) {
  const [rutas, setRutas] = useState(null)
  const [editando, setEditando] = useState(null) // null = lista, 'nueva' o el id

  const cargar = useCallback(() => hacer(async () => setRutas(await api.rutas())), [hacer])
  useEffect(() => { cargar() }, [cargar])

  const borrar = async (r) => {
    if (!window.confirm(`¿Eliminar "${r.nombre}" con sus paradas y reportes?`)) return
    if (await hacer(() => api.admin.borrarRuta(r.id), 'Ruta eliminada')) {
      setRutas(await api.rutas())
    }
  }

  if (editando) {
    return (
      <EditorRuta
        key={editando}
        id={editando === 'nueva' ? null : editando}
        hacer={hacer}
        onCreada={setEditando}
        onVolver={() => { setEditando(null); cargar() }}
      />
    )
  }

  return (
    <section>
      <div className="titulo">
        <h1>Rutas y paradas</h1>
        <button className="boton" onClick={() => setEditando('nueva')}>Nueva ruta</button>
      </div>
      {rutas?.length === 0 && <p className="vacio">Todavía no hay rutas. Crea la primera y dibuja su trazo en el mapa.</p>}
      <ul className="filas">
        {rutas?.map((r) => (
          <li key={r.id}>
            <i className="color" style={{ background: r.color }} />
            <div className="dato"><strong>{r.nombre}</strong><small>${Number(r.tarifa).toFixed(2)}</small></div>
            <button className="boton suave" onClick={() => setEditando(r.id)}>Editar</button>
            <button className="boton peligro" onClick={() => borrar(r)}>Eliminar</button>
          </li>
        ))}
      </ul>
    </section>
  )
}

function ClicsMapa({ onClic }) {
  useMapEvents({ click: (e) => onClic({ lat: e.latlng.lat, lng: e.latlng.lng }) })
  return null
}

function Encuadrar({ trazo }) {
  const map = useMap()
  useEffect(() => {
    if (trazo?.length > 1) map.fitBounds(trazo.map((p) => [p.lat, p.lng]), { padding: [30, 30] })
  }, [trazo, map])
  return null
}

function EditorRuta({ id, hacer, onCreada, onVolver }) {
  const [ruta, setRuta] = useState(id ? null : NUEVA)
  const [guardado, setGuardado] = useState({ trazo: [], paradas: [] })
  // Los clics en el mapa dibujan el trazo, ponen una parada o no hacen nada
  const [modo, setModo] = useState(id ? null : 'trazo')
  const [vertices, setVertices] = useState([])
  const [parada, setParada] = useState(null)

  const cargar = useCallback(async () => {
    if (!id) return
    const d = await hacer(() => api.ruta(id))
    if (!d) return
    setRuta({ nombre: d.nombre, color: d.color, tarifa: String(d.tarifa) })
    setGuardado({ trazo: d.trazo, paradas: d.paradas })
  }, [id, hacer])
  useEffect(() => { cargar() }, [cargar])

  if (!ruta) return <p className="vacio">Cargando…</p>

  const cambiar = (e) => setRuta({ ...ruta, [e.target.name]: e.target.value })

  const clic = (punto) => {
    if (modo === 'trazo') setVertices((v) => [...v, punto])
    if (modo === 'parada') {
      setParada((p) => ({ nombre: '', ...p, ...punto }))
      setModo(null)
    }
  }

  const guardar = async (e) => {
    e.preventDefault()
    const datos = { ...ruta, tarifa: Number(ruta.tarifa), trazo: modo === 'trazo' || vertices.length ? vertices : null }
    if (datos.trazo && datos.trazo.length < 2) {
      await hacer(() => Promise.reject(new Error('Marca al menos 2 puntos del trazo en el mapa')))
      return
    }
    const r = await hacer(
      () => (id ? api.admin.editarRuta(id, datos) : api.admin.crearRuta(datos)),
      id ? 'Ruta guardada' : 'Ruta creada. Ahora agrega sus paradas',
    )
    if (!r) return
    if (!id) return onCreada(r.id)
    setVertices([])
    setModo(null)
    const d = await api.ruta(id)
    setGuardado({ trazo: d.trazo, paradas: d.paradas })
  }

  const refrescarParadas = async () => {
    const d = await api.ruta(id)
    setGuardado((g) => ({ ...g, paradas: d.paradas }))
  }

  const guardarParada = async (e) => {
    e.preventDefault()
    const datos = { rutaId: id, nombre: parada.nombre, lat: parada.lat, lng: parada.lng }
    const ok = await hacer(
      () => (parada.id ? api.admin.editarParada(parada.id, datos) : api.admin.crearParada(datos)),
      'Parada guardada',
    )
    if (!ok) return
    setParada(null)
    refrescarParadas()
  }

  const borrarParada = async (p) => {
    if (!window.confirm(`¿Eliminar la parada "${p.nombre}"?`)) return
    if (await hacer(() => api.admin.borrarParada(p.id), 'Parada eliminada')) refrescarParadas()
  }

  const trazoVisible = modo === 'trazo' || vertices.length ? vertices : guardado.trazo
  const instruccion = {
    trazo: 'Toca el mapa para marcar el recorrido, en orden.',
    parada: 'Toca el mapa donde está la parada.',
  }[modo]

  return (
    <section>
      <div className="titulo">
        <h1>{id ? 'Editar ruta' : 'Nueva ruta'}</h1>
        <button className="boton suave" onClick={onVolver}>Volver a la lista</button>
      </div>
      <div className="editor">
        <div>
          <form className="formulario" onSubmit={guardar}>
            <label>Nombre
              <input name="nombre" value={ruta.nombre} onChange={cambiar} required maxLength={80} />
            </label>
            <div className="dos">
              <label>Tarifa
                <input name="tarifa" type="number" min="0" max="999" step="0.5" value={ruta.tarifa} onChange={cambiar} required />
              </label>
              <label>Color
                <input name="color" type="color" value={ruta.color} onChange={cambiar} />
              </label>
            </div>
            <div className="acciones">
              {modo === 'trazo' ? (
                <>
                  <button type="button" className="boton suave" disabled={!vertices.length} onClick={() => setVertices((v) => v.slice(0, -1))}>
                    Quitar último punto
                  </button>
                  {id && (
                    <button type="button" className="boton suave" onClick={() => { setVertices([]); setModo(null) }}>
                      Conservar trazo actual
                    </button>
                  )}
                </>
              ) : (
                <button type="button" className="boton suave" onClick={() => { setVertices([]); setModo('trazo') }}>Redibujar trazo</button>
              )}
              <button className="boton">Guardar ruta</button>
            </div>
          </form>

          {id && (
            <>
              <div className="titulo chico">
                <h2>Paradas</h2>
                <button className="boton suave" onClick={() => { setParada(null); setModo('parada') }}>Agregar parada</button>
              </div>
              {parada && (
                <form className="formulario" onSubmit={guardarParada}>
                  <label>Nombre de la parada
                    <input value={parada.nombre} onChange={(e) => setParada({ ...parada, nombre: e.target.value })} required maxLength={80} autoFocus />
                  </label>
                  <div className="acciones">
                    <button type="button" className="boton suave" onClick={() => setModo('parada')}>Mover en el mapa</button>
                    <button type="button" className="boton suave" onClick={() => setParada(null)}>Cancelar</button>
                    <button className="boton">Guardar parada</button>
                  </div>
                </form>
              )}
              {guardado.paradas.length === 0 && !parada && <p className="vacio">Esta ruta no tiene paradas.</p>}
              <ul className="filas">
                {guardado.paradas.map((p) => (
                  <li key={p.id}>
                    <div className="dato"><strong>{p.nombre}</strong></div>
                    <button className="boton suave" onClick={() => setParada(p)}>Editar</button>
                    <button className="boton peligro" onClick={() => borrarParada(p)}>Eliminar</button>
                  </li>
                ))}
              </ul>
            </>
          )}
        </div>

        <div className={`mapa-editor ${modo ? 'marcando' : ''}`}>
          {instruccion && <p className="instruccion">{instruccion}</p>}
          <MapContainer center={CENTRO_CUERNAVACA} zoom={13} className="lienzo">
            <TileLayer
              attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
              url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
              crossOrigin="anonymous"
            />
            <ClicsMapa onClic={clic} />
            <Encuadrar trazo={guardado.trazo} />
            <Polyline positions={trazoVisible.map((p) => [p.lat, p.lng])} pathOptions={{ color: ruta.color, weight: 6 }} interactive={false} />
            {vertices.map((v, i) => (
              <CircleMarker key={i} center={[v.lat, v.lng]} radius={5} interactive={false} pathOptions={{ color: ruta.color, fillColor: '#fff', fillOpacity: 1 }} />
            ))}
            {guardado.paradas.filter((p) => p.id !== parada?.id).map((p) => (
              <CircleMarker key={`p${p.id}`} center={[p.lat, p.lng]} radius={8} pathOptions={{ color: ruta.color, fillColor: '#fff', fillOpacity: 1, weight: 3 }}>
                <Tooltip>{p.nombre}</Tooltip>
              </CircleMarker>
            ))}
            {parada && (
              <CircleMarker center={[parada.lat, parada.lng]} radius={10} pathOptions={{ color: '#14213d', fillColor: '#fca311', fillOpacity: 1, weight: 3 }} />
            )}
          </MapContainer>
        </div>
      </div>
    </section>
  )
}
