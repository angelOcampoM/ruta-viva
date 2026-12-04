import { useCallback, useState } from 'react'
import Rutas from './Rutas.jsx'
import Usuarios from './Usuarios.jsx'
import Reportes from './Reportes.jsx'

const SECCIONES = { rutas: 'Rutas y paradas', usuarios: 'Usuarios', reportes: 'Reportes' }

export default function Admin({ usuario }) {
  const [seccion, setSeccion] = useState('rutas')
  const [mensaje, setMensaje] = useState(null)

  /** Ejecuta una accion contra la API y muestra como salio. Devuelve null si fallo. */
  const hacer = useCallback(async (accion, exito) => {
    try {
      const resultado = await accion()
      // Las cargas de datos no llevan mensaje: no deben borrar el de la accion anterior
      if (exito) setMensaje({ texto: exito })
      return resultado ?? true
    } catch (e) {
      setMensaje({ texto: e.message, error: true })
      return null
    }
  }, [])

  return (
    <main className="admin">
      <nav className="subpestanas" aria-label="Catálogos">
        {Object.entries(SECCIONES).map(([clave, texto]) => (
          <button key={clave} aria-current={seccion === clave} onClick={() => { setSeccion(clave); setMensaje(null) }}>
            {texto}
          </button>
        ))}
      </nav>
      {mensaje && (
        <p className={mensaje.error ? 'error' : 'exito'} role={mensaje.error ? 'alert' : 'status'}>{mensaje.texto}</p>
      )}
      {seccion === 'rutas' && <Rutas hacer={hacer} />}
      {seccion === 'usuarios' && <Usuarios hacer={hacer} yo={usuario} />}
      {seccion === 'reportes' && <Reportes hacer={hacer} />}
    </main>
  )
}
