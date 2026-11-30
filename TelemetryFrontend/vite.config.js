import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Port 3000 matches the origin allowed by the server's CORS defaults.
export default defineConfig({
  plugins: [react()],
  server: { port: 3000 },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          react: ['react', 'react-dom', 'react-router-dom'],
          charts: ['recharts'],
        },
      },
    },
  },
})
