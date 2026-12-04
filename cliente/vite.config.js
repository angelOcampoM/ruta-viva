import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// VITE_BASE es la ruta del proxy donde vive el front, ej. /rutaviva/
// En desarrollo (npm run dev) manda /api al Spring local en el 8080, sin el prefijo,
// igual que lo hace nginx en la EC2.
export default defineConfig({
  base: process.env.VITE_BASE || '/',
  plugins: [react()],
  server: {
    proxy: {
      '/api': { target: 'http://localhost:8080', ws: true, rewrite: (ruta) => ruta.replace(/^\/api/, '') },
    },
  },
})
