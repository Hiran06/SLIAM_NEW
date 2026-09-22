import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';
import viteTsconfigPaths from 'vite-tsconfig-paths';

export default defineConfig({
  // depending on your application, base can also be "/"
  base: '/',
  plugins: [react(), viteTsconfigPaths()],
  define: {
    global: 'window',
    'import.meta.env.VITE_APP_AZUREAD_INTERNAL_CLIENTID': JSON.stringify(
      process.env.VITE_APP_AZUREAD_INTERNAL_CLIENTID
    ),
    'import.meta.env.VITE_APP_AZUREAD_INTERNAL_AUTHORITY': JSON.stringify(
      process.env.VITE_APP_AZUREAD_INTERNAL_AUTHORITY
    ),
    'import.meta.env.VITE_APP_AZUREAD_INTERNAL_SCOPES': JSON.stringify(
      process.env.VITE_APP_AZUREAD_INTERNAL_SCOPES
    ),
    'import.meta.env.VITE_APP_AZUREAD_INTERNAL_REDIRECT_URL': JSON.stringify(
      process.env.VITE_APP_AZUREAD_INTERNAL_REDIRECT_URL
    ),
    'import.meta.env.VITE_APP_INTERNAL_API_URL': JSON.stringify(
      process.env.VITE_APP_INTERNAL_API_URL
    ),
    'import.meta.env.VITE_APP_AZUREAD_B2C_CLIENTID': JSON.stringify(
      process.env.VITE_APP_AZUREAD_B2C_CLIENTID
    ),
    'import.meta.env.VITE_APP_AZUREAD_B2C_AUTHORITY': JSON.stringify(
      process.env.VITE_APP_AZUREAD_B2C_AUTHORITY
    ),
    'import.meta.env.VITE_APP_AZUREAD_B2C_SCOPES': JSON.stringify(
      process.env.VITE_APP_AZUREAD_B2C_SCOPES
    ),
    'import.meta.env.VITE_APP_AZUREAD_B2C_KNOWNAUTHORITIES': JSON.stringify(
      process.env.VITE_APP_AZUREAD_B2C_KNOWNAUTHORITIES
    ),
    'import.meta.env.VITE_APP_AZUREAD_B2C_REDIRECT_URL': JSON.stringify(
      process.env.VITE_APP_AZUREAD_B2C_REDIRECT_URL
    ),
    'import.meta.env.VITE_APP_EXTERNAL_API_URL': JSON.stringify(
      process.env.VITE_APP_EXTERNAL_API_URL
    ),
    'import.meta.env.VITE_APP_RESET_DATA': JSON.stringify(
      process.env.VITE_APP_RESET_DATA ?? 'false'
    ),
  },
  resolve: {
    alias: [],
  },
  server: {
    // this ensures that the browser opens upon server start
    open: true,
    // this sets a default port to 3000
    port: 3000,
  },
});
