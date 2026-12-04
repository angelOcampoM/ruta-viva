import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

const TIPOS = { LLENA: 'Va llena', NO_PASO: 'No pasó', DESVIO: 'Desvío' }

export default function Reportes({ hacer }) {
  const [reportes, setReportes] = useState(null)
  const [rutas, setRutas] = useState([])

  const cargar = useCallback(
    () => hacer(async () => {
      const [rep, r] = await Promise.all([api.admin.reportes(), api.rutas()])
      setReportes(rep)
      setRutas(r)
    }),
    [hacer],
  )
  useEffect(() => { cargar() }, [cargar])

  const borrar = async (id) => {
    if (await hacer(() => api.admin.borrarReporte(id), 'Reporte eliminado')) {
      setReportes((lista) => lista.filter((r) => r.id !== id))
    }
  }

  return (
    <section>
      <div className="titulo">
        <h1>Reportes</h1>
        <button className="boton suave" onClick={cargar}>Actualizar</button>
      </div>
      {reportes?.length === 0 && <p className="vacio">No hay reportes de pasajeros.</p>}
      <ul className="filas">
        {reportes?.map((r) => (
          <li key={r.id}>
            <div className="dato">
              <strong>{TIPOS[r.tipo]}</strong>
              <small>{rutas.find((x) => x.id === r.rutaId)?.nombre}</small>
            </div>
            <time>{new Date(r.creadoEn).toLocaleString('es-MX', { dateStyle: 'medium', timeStyle: 'short' })}</time>
            <button className="boton peligro" onClick={() => borrar(r.id)}>Eliminar</button>
          </li>
        ))}
      </ul>
    </section>
  )
}
