import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
//import basicSsl from '@vitejs/plugin-basic-ssl'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  // The app uses VITE_BACKEND_URL for direct calls; when it is empty the app
  // builds relative URLs that are proxied here. VITE_BACKEND_PROXY_TARGET (with a
  // fallback to VITE_BACKEND_URL) controls where the dev proxy forwards /api.
  const backendBaseUrl = env.VITE_BACKEND_PROXY_TARGET || env.VITE_BACKEND_URL || 'http://localhost:8080'

  return {
    plugins: [
      vue(),
      //basicSsl(),
    ],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      },
    },

    server: {
      host: true,
      allowedHosts: true,
      proxy: {
        '/api': {
          target: backendBaseUrl,
          changeOrigin: true,
          // Strip the browser Origin header so the backend treats the proxied
          // request as same-origin (non-CORS) and doesn't reject it against its
          // configured frontend-url.
          configure: (proxy) => {
            proxy.on('proxyReq', (proxyReq) => {
              proxyReq.removeHeader('origin')
            })
          },
        }
      }
    }
  }
})