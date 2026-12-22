import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Si el 5173 está ocupado, falla en lugar de cambiar de puerto: el backend
    // solo acepta peticiones con origen http://localhost:5173 (ADR-0004).
    strictPort: true,
    proxy: {
      // El navegador habla solo con el puerto 5173 y Vite reenvía /api al backend.
      // Así página y API comparten origen: no hace falta CORS y la cookie
      // SameSite=Strict funciona.
      '/api': { target: 'http://localhost:8080' },
    },
  },
})