import { useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'

/**
 * Se conecta por STOMP a /ws y escucha los canales de la ruta elegida.
 * Si el WebSocket no conecta, App sigue funcionando con el polling de 5 s.
 */
export function useTiempoReal(rutaId, { onUnidad, onReporte }) {
  const [conectado, setConectado] = useState(false)
  const clienteRef = useRef(null)
  const handlers = useRef({ onUnidad, onReporte })
  handlers.current = { onUnidad, onReporte }

  useEffect(() => {
    const protocolo = window.location.protocol === 'https:' ? 'wss' : 'ws'
    const cliente = new Client({
      brokerURL: `${protocolo}://${window.location.host}/ws`,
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
  }, [])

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
