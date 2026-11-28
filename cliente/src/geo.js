const R = 6371000

export function distancia(a, b) {
  const rad = (x) => (x * Math.PI) / 180
  const dLat = rad(b.lat - a.lat)
  const dLng = rad(b.lng - a.lng)
  const h =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(rad(a.lat)) * Math.cos(rad(b.lat)) * Math.sin(dLng / 2) ** 2
  return 2 * R * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h))
}

/**
 * Crea un "caminante" que avanza sobre el trazo a cierta velocidad.
 * Lo usa el simulador para la demo cuando no hay GPS dentro del salon.
 */
export function caminante(trazo, kmh) {
  const acumulado = [0]
  for (let i = 1; i < trazo.length; i++) {
    acumulado.push(acumulado[i - 1] + distancia(trazo[i - 1], trazo[i]))
  }
  const total = acumulado[acumulado.length - 1]
  let recorrido = 0

  return function avanzar(segundos) {
    recorrido = (recorrido + (kmh / 3.6) * segundos) % total
    let i = 1
    while (i < acumulado.length - 1 && acumulado[i] < recorrido) i++
    const tramo = acumulado[i] - acumulado[i - 1] || 1
    const t = (recorrido - acumulado[i - 1]) / tramo
    const a = trazo[i - 1]
    const b = trazo[i]
    return { lat: a.lat + (b.lat - a.lat) * t, lng: a.lng + (b.lng - a.lng) * t }
  }
}
