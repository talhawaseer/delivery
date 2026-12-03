import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: { "/api": "http://127.0.0.1:8000" },
  },
  preview: {
    host: "127.0.0.1",
    port: 4173,
    strictPort: true,
    proxy: {
      "/api": { target: "http://127.0.0.1:8000", headers: { "X-Forwarded-Proto": "https" } },
      "/admin/login": { target: "http://127.0.0.1:8000", headers: { "X-Forwarded-Proto": "https" } },
      "/static": { target: "http://127.0.0.1:8000", headers: { "X-Forwarded-Proto": "https" } },
    },
  },
  test: {
    environment: "jsdom",
    setupFiles: "./src/test/setup.ts",
    exclude: ["e2e/**", "node_modules/**", "dist/**"],
  },
});
