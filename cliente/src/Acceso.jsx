import { useState } from 'react'
import { api } from './api.js'

export default function Acceso({ onEntrar, aviso }) {
  const [registro, setRegistro] = useState(false)
  const [error, setError] = useState(null)
  const [enviando, setEnviando] = useState(false)

  const enviar = async (e) => {
    e.preventDefault()
    const datos = Object.fromEntries(new FormData(e.currentTarget))
    setError(null)
    setEnviando(true)
    try {
      onEntrar(await (registro ? api.registro(datos) : api.login(datos)))
    } catch (err) {
      setError(err.message)
      setEnviando(false)
    }
  }

  return (
    <main className="acceso">
      <form className="tarjeta" onSubmit={enviar}>
        <img src={`${import.meta.env.BASE_URL}bus.svg`} alt="" width="56" height="56" />
        <h1>Ruta Viva</h1>
        <p className="meta">{registro ? 'Crea tu cuenta de pasajero.' : 'Mira dónde va tu ruta antes de salir.'}</p>
        {aviso && !error && <p className="nota-aviso" role="status">{aviso}</p>}
        {registro && (
          <label>Nombre
            <input name="nombre" required maxLength={80} autoComplete="name" />
          </label>
        )}
        <label>Correo
          <input name="correo" type="email" required maxLength={120} autoComplete="email" />
        </label>
        <label>Contraseña
          <input
            name="contrasena"
            type="password"
            required
            minLength={registro ? 8 : undefined}
            maxLength={72}
            autoComplete={registro ? 'new-password' : 'current-password'}
          />
          {registro && <small>Mínimo 8 caracteres.</small>}
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <button className="principal" disabled={enviando}>
          {enviando ? 'Un momento…' : registro ? 'Crear cuenta' : 'Entrar'}
        </button>
        <button type="button" className="link" onClick={() => { setRegistro((v) => !v); setError(null) }}>
          {registro ? 'Ya tengo cuenta' : 'Crear una cuenta'}
        </button>
      </form>
    </main>
  )
}
