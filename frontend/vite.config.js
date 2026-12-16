import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // During development, send API calls to Spring Boot
    proxy: { "/api": "http://localhost:8080" },
  },
  build: {
    // Spring Boot serves the built files from here
    outDir: "../backend/src/main/resources/static",
    emptyOutDir: true,
  },
});
