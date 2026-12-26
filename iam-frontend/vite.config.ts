import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";
import path from "node:path";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    // Recharts 3 currently resolves react-redux through an incomplete package
    // export in this toolchain; use its published browser ESM build directly.
    alias: {
      "react-redux": path.resolve(__dirname, "node_modules/react-redux/dist/react-redux.legacy-esm.js")
    }
  },
  server: {
    port: 3000,
    proxy: {
      "/api": "http://localhost:9000",
      "/csrf": "http://localhost:9000",
      "/oauth2": "http://localhost:9000",
      "/.well-known": "http://localhost:9000",
      "/connect": "http://localhost:9000",
      "/login": "http://localhost:9000",
      "/logout": "http://localhost:9000"
    }
  },
  build: {
    outDir: "../iam-service/iam-main/src/main/resources/static",
    emptyOutDir: true
  }
});
