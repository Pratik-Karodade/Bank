import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// Backend URL is configurable so the proxy works for any topology.
const target = process.env.API_TARGET ?? "http://localhost:8081";

export default defineConfig({
  plugins: [react()],
  server: { port: 5173, proxy: { "/api": { target, changeOrigin: true } } },
});
