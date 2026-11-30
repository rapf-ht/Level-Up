import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Encaminha /api para o backend local. Usado pelo modo "tunnel" (apresentar pelo próprio PC):
// o site e a API saem pelo mesmo endereço público, então não há CORS. O cabeçalho Origin é
// retirado porque, do ponto de vista do backend, a chamada vem do próprio servidor.
const apiProxy = {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true,
    configure: (proxy) => proxy.on('proxyReq', (req) => req.removeHeader('origin')),
  },
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: { proxy: apiProxy },
  preview: { proxy: apiProxy, allowedHosts: ['.trycloudflare.com'] },
})
