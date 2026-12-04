package mx.utez.rutaviva.model;

/**
 * SUPERADMIN: administra rutas, paradas, usuarios y reportes.
 * CHOFER: comparte la posicion oficial de la unidad en su ruta asignada.
 * PASAJERO: consulta el mapa, comparte su ubicacion y manda reportes.
 */
public enum Rol {
    SUPERADMIN,
    CHOFER,
    PASAJERO
}
