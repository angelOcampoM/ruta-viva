import { useEffect, useState } from 'react'
import { API_URL } from './api.js'

const BASE = import.meta.env.BASE_URL

export function registrarServiceWorker() {
  if (!import.meta.env.PROD || !('serviceWorker' in navigator)) return
  window.addEventListener('load', () => {
    navigator.serviceWorker
      .register(`${BASE}sw.js?api=${encodeURIComponent(API_URL)}`, { scope: BASE })
      .catch((e) => console.error('No se pudo registrar el service worker', e))
  })
}

/** Al cerrar sesion no deben quedar datos guardados de esa cuenta. */
export async function borrarDatosGuardados() {
  if ('caches' in window) await caches.delete(`datos:${BASE}`)
}

export function useEnLinea() {
  const [enLinea, setEnLinea] = useState(navigator.onLine)
  useEffect(() => {
    const actualizar = () => setEnLinea(navigator.onLine)
    const segunServidor = (e) => setEnLinea(e.detail)
    window.addEventListener('rv-red', segunServidor)
    window.addEventListener('online', actualizar)
    window.addEventListener('offline', actualizar)
    return () => {
      window.removeEventListener('rv-red', segunServidor)
      window.removeEventListener('online', actualizar)
      window.removeEventListener('offline', actualizar)
    }
  }, [])
  return enLinea
}

// Chrome y Android avisan cuando la app se puede instalar; a veces antes de que React cargue
let eventoInstalar = null
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault()
  eventoInstalar = e
  window.dispatchEvent(new Event('rv-instalable'))
})

export function useInstalar() {
  const [puede, setPuede] = useState(Boolean(eventoInstalar))
  useEffect(() => {
    const si = () => setPuede(true)
    const no = () => setPuede(false)
    window.addEventListener('rv-instalable', si)
    window.addEventListener('appinstalled', no)
    return () => {
      window.removeEventListener('rv-instalable', si)
      window.removeEventListener('appinstalled', no)
    }
  }, [])
  const instalar = async () => {
    await eventoInstalar?.prompt()
    eventoInstalar = null
    setPuede(false)
  }
  return puede ? instalar : null
}
