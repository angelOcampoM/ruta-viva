import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

const ROLES = { PASAJERO: 'Pasajero', CHOFER: 'Chofer', SUPERADMIN: 'SuperAdmin' }
const NUEVO = { nombre: '', correo: '', contrasena: '', rol: 'CHOFER', activo: true, rutaId: '' }

export default function Usuarios({ hacer, yo }) {
  const [usuarios, setUsuarios] = useState(null)
  const [rutas, setRutas] = useState([])
  const [form, setForm] = useState(null)

  const cargar = useCallback(
    () => hacer(async () => {
      const [u, r] = await Promise.all([api.admin.usuarios(), api.rutas()])
      setUsuarios(u)
      setRutas(r)
    }),
    [hacer],
  )
  useEffect(() => { cargar() }, [cargar])

  const refrescar = async () => setUsuarios(await api.admin.usuarios())
  const campo = (nombre) => ({ value: form[nombre], onChange: (e) => setForm({ ...form, [nombre]: e.target.value }) })

  const guardar = async (e) => {
    e.preventDefault()
    const datos = {
      nombre: form.nombre,
      correo: form.correo,
      contrasena: form.contrasena,
      rol: form.rol,
      activo: form.activo,
      rutaId: form.rol === 'CHOFER' && form.rutaId ? Number(form.rutaId) : null,
    }
    const ok = await hacer(
      () => (form.id ? api.admin.editarUsuario(form.id, datos) : api.admin.crearUsuario(datos)),
      form.id ? 'Usuario guardado' : 'Usuario creado',
    )
    if (!ok) return
    setForm(null)
    refrescar()
  }

  const borrar = async (u) => {
    if (!window.confirm(`¿Eliminar la cuenta de ${u.nombre}?`)) return
    if (await hacer(() => api.admin.borrarUsuario(u.id), 'Usuario eliminado')) refrescar()
  }

  return (
    <section>
      <div className="titulo">
        <h1>Usuarios</h1>
        {!form && <button className="boton" onClick={() => setForm(NUEVO)}>Nuevo usuario</button>}
      </div>

      {form && (
        <form className="formulario angosto" onSubmit={guardar}>
          <label>Nombre<input {...campo('nombre')} required maxLength={80} /></label>
          <label>Correo<input type="email" {...campo('correo')} required maxLength={120} autoComplete="off" /></label>
          <label>Contraseña
            <input type="password" {...campo('contrasena')} required={!form.id} minLength={8} maxLength={72} autoComplete="new-password" />
            <small>{form.id ? 'Déjala vacía para no cambiarla.' : 'Mínimo 8 caracteres.'}</small>
          </label>
          <label>Rol
            <select {...campo('rol')} disabled={form.id === yo.id}>
              {Object.entries(ROLES).map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
          </label>
          {form.rol === 'CHOFER' && (
            <label>Ruta asignada
              <select {...campo('rutaId')}>
                <option value="">Sin asignar</option>
                {rutas.map((r) => <option key={r.id} value={r.id}>{r.nombre}</option>)}
              </select>
            </label>
          )}
          <label className="casilla">
            <input type="checkbox" checked={form.activo} disabled={form.id === yo.id} onChange={(e) => setForm({ ...form, activo: e.target.checked })} />
            Cuenta activa
          </label>
          <div className="acciones">
            <button type="button" className="boton suave" onClick={() => setForm(null)}>Cancelar</button>
            <button className="boton">Guardar usuario</button>
          </div>
        </form>
      )}

      <ul className="filas">
        {usuarios?.map((u) => (
          <li key={u.id} className={u.activo ? '' : 'inactivo'}>
            <div className="dato">
              <strong>{u.nombre}</strong>
              <small>{u.correo}</small>
            </div>
            <span className="etiqueta">
              {ROLES[u.rol]}{u.rutaId ? `: ${rutas.find((r) => r.id === u.rutaId)?.nombre ?? ''}` : ''}{u.activo ? '' : ' (inactivo)'}
            </span>
            <button className="boton suave" onClick={() => setForm({ ...u, contrasena: '', rutaId: u.rutaId ?? '' })}>Editar</button>
            <button className="boton peligro" disabled={u.id === yo.id} onClick={() => borrar(u)}>Eliminar</button>
          </li>
        ))}
      </ul>
    </section>
  )
}
