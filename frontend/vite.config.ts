import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/auth': 'http://localhost:8080',
      '/users': 'http://localhost:8080',
      '/work-entries': 'http://localhost:8080',
      '/leave-requests': 'http://localhost:8080',
      '/wfh-requests': 'http://localhost:8080',
      '/periods': 'http://localhost:8080',
      '/validation-runs': 'http://localhost:8080',
      '/mismatches': 'http://localhost:8080',
      '/notifications': 'http://localhost:8080',
      '/exports': 'http://localhost:8080'
    }
  }
});
