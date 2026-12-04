import { useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { API_URL } from './api.js'

/**
 * Se conecta por STOMP a la API y escucha los canales de la ruta elegida.
 * Si el WebSocket no conecta, App sigue funcionando con el polling de 5 s.
 */
export function useTiempoReal(rutaId, token, { onUnidad, onReporte }) {
  const [conectado, setConectado] = useState(false)
  const clienteRef = useRef(null)
  const handlers = useRef({ onUnidad, onReporte })
  handlers.current = { onUnidad, onReporte }

  useEffect(() => {
    const protocolo = window.location.protocol === 'https:' ? 'wss' : 'ws'
    const cliente = new Client({
      brokerURL: `${protocolo}://${window.location.host}${API_URL}/ws`,
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => setConectado(true),
      onDisconnect: () => setConectado(false),
      onWebSocketClose: () => setConectado(false),
    })
    cliente.activate()
    clienteRef.current = cliente
    return () => {
      cliente.deactivate()
    }
  }, [token])

  useEffect(() => {
    const cliente = clienteRef.current
    if (!cliente || !conectado || !rutaId) return
    const subs = [
      cliente.subscribe(`/topic/ruta/${rutaId}`, (msg) => handlers.current.onUnidad?.(JSON.parse(msg.body))),
      cliente.subscribe(`/topic/ruta/${rutaId}/reportes`, (msg) => handlers.current.onReporte?.(JSON.parse(msg.body))),
    ]
    return () => subs.forEach((s) => s.unsubscribe())
  }, [rutaId, conectado])

  return conectado
}
