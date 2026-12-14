import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  preview: {
    allowedHosts: ["creative-possibility-production-ac5bf463.up.railway.app"],
  },
});
