import { useCallback, useEffect, useState } from 'react'
import { api, pendientes, sesion as almacen } from './api.js'
import { borrarDatosGuardados, useEnLinea, useInstalar } from './pwa.js'
import Acceso from './Acceso.jsx'
import Mapa from './Mapa.jsx'
import Admin from './admin/Admin.jsx'

const NOMBRE_ROL = { SUPERADMIN: 'SuperAdmin', CHOFER: 'Chofer', PASAJERO: 'Pasajero' }

export default function App() {
  const [sesion, setSesion] = useState(almacen.leer)
  const [vista, setVista] = useState('mapa')
  const [enVivo, setEnVivo] = useState(false)
  const [avisoAcceso, setAvisoAcceso] = useState(null)
  const enLinea = useEnLinea()
  const instalar = useInstalar()

  const entrar = (s) => {
    almacen.guardar(s)
    setAvisoAcceso(null)
    setVista(s.usuario.rol === 'SUPERADMIN' ? 'admin' : 'mapa')
    setSesion(s)
  }

  const salir = useCallback((motivo) => {
    almacen.borrar()
    borrarDatosGuardados()
    setAvisoAcceso(motivo ?? null)
    setSesion(null)
  }, [])

  useEffect(() => {
    const vencida = () => salir('Tu sesión terminó. Vuelve a entrar.')
    window.addEventListener('rv-sesion-vencida', vencida)
    return () => window.removeEventListener('rv-sesion-vencida', vencida)
  }, [salir])

  // Al abrir o recuperar internet: datos frescos del usuario (pudo cambiar su rol) y reportes pendientes
  const token = sesion?.token
  useEffect(() => {
    if (!token || !enLinea) return
    api.yo()
      .then((usuario) => {
        const s = { token, usuario }
        almacen.guardar(s)
        setSesion(s)
      })
      .catch(() => {})
    pendientes.enviar()
  }, [token, enLinea])

  const avisoConexion = !enLinea && (
    <div className="sin-conexion" role="status">
      Sin conexión. Ves la última información guardada.
    </div>
  )

  if (!sesion) {
    return (
      <>
        {avisoConexion}
        <Acceso onEntrar={entrar} aviso={avisoAcceso} />
      </>
    )
  }

  const { usuario } = sesion
  const esAdmin = usuario.rol === 'SUPERADMIN'

  return (
    <div className="app">
      <header className="barra">
        <div className="marca">
          <img src={`${import.meta.env.BASE_URL}bus.svg`} alt="" width="28" height="28" />
          <span>Ruta Viva</span>
        </div>
        {esAdmin && (
          <nav className="pestanas" aria-label="Secciones">
            <button aria-current={vista === 'admin'} onClick={() => setVista('admin')}>Administrar</button>
            <button aria-current={vista === 'mapa'} onClick={() => setVista('mapa')}>Mapa</button>
          </nav>
        )}
        <div className="cuenta">
          {vista === 'mapa' && enLinea && (
            <span className={`estado ${enVivo ? 'on' : ''}`} title={enVivo ? 'Tiempo real conectado' : 'Se actualiza cada 5 segundos'}>
              <i /> {enVivo ? 'En vivo' : 'Cada 5 s'}
            </span>
          )}
          {instalar && <button className="boton-barra" onClick={instalar}>Instalar</button>}
          <span className="quien">{usuario.nombre}<small>{NOMBRE_ROL[usuario.rol]}</small></span>
          <button className="boton-barra" onClick={() => salir()}>Salir</button>
        </div>
      </header>
      {avisoConexion}
      {esAdmin && vista === 'admin'
        ? <Admin usuario={usuario} />
        : <Mapa key={`${usuario.rol}-${usuario.rutaId}`} usuario={usuario} token={token} enLinea={enLinea} onEnVivo={setEnVivo} />}
    </div>
  )
}
