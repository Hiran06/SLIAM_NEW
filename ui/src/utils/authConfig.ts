import { IdTokenClaims } from '@azure/msal-browser';

export const msalConfig = {
  internal: {
    auth: {
      clientId: import.meta.env.VITE_APP_AZUREAD_INTERNAL_CLIENTID,
      authority: import.meta.env.VITE_APP_AZUREAD_INTERNAL_AUTHORITY,
      redirectUri: import.meta.env.VITE_APP_AZUREAD_INTERNAL_REDIRECT_URL,
    },
    cache: {
      cacheLocation: 'localStorage', // This configures where your cache will be stored
      storeAuthStateInCookie: true, // Set this to "true" if you are having issues on IE11 or Edge
    },
  },
  external: {
    auth: {
      clientId: import.meta.env.VITE_APP_AZUREAD_B2C_CLIENTID,
      authority: import.meta.env.VITE_APP_AZUREAD_B2C_AUTHORITY,
      redirectUri: import.meta.env.VITE_APP_AZUREAD_B2C_REDIRECT_URL,
      knownAuthorities: [import.meta.env.VITE_APP_AZUREAD_B2C_KNOWNAUTHORITIES],
    },
    cache: {
      cacheLocation: 'localStorage', // This configures where your cache will be stored
      storeAuthStateInCookie: true, // Set this to "true" if you are having issues on IE11 or Edge
    },
  },
};

export const loginRequest = {
  internal: {
    scopes: [import.meta.env.VITE_APP_AZUREAD_INTERNAL_SCOPES],
    forceRefresh: true,
  },
  external: {
    scopes: [import.meta.env.VITE_APP_AZUREAD_B2C_SCOPES],
    forceRefresh: true,
  },
};

export const graphConfig = {
  graphMeEndpoint: 'https://graph.microsoft.com/v1.0/me',
};

export const REQUIRED_ROLES = ['ncr-admin', 'ncr-client', 'ncr-user'];

export interface CustomIdTokenClaims extends IdTokenClaims {
  name?: string;
  preferred_username?: string;
}

export interface DecodedToken {
  roles?: string[];
}
