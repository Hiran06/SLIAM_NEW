import axios from 'axios';

export const BASE_URL = `${import.meta.env.VITE_APP_API_URL}`;

export const axiosDefault = axios.create({
  baseURL: `${import.meta.env.VITE_APP_EXTERNAL_API_URL}`,
  headers: {
    'Content-Type': 'application/json',
  },
});

export const axiosMultipart = axios.create({
  baseURL: `${import.meta.env.VITE_APP_INTERNAL_API_URL}`,
  headers: {
    'Content-Type': 'multipart/form-data text/any',
  },
  withCredentials: true,
});

export const axiosPrivate = axios.create({
  baseURL:
    localStorage.getItem('authType') === 'internal'
      ? `${import.meta.env.VITE_APP_INTERNAL_API_URL}`
      : `${import.meta.env.VITE_APP_EXTERNAL_API_URL}`,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true,
});

// Attach token from localStorage on every request so that API calls
// made before the React useAxiosPrivate interceptor is registered
// (e.g. on hard refresh) still carry the Authorization header.
// eslint-disable-next-line no-param-reassign
axiosPrivate.interceptors.request.use((config) => {
  if (!config.headers.Authorization) {
    const token = localStorage.getItem('accessToken');
    if (token) {
      // eslint-disable-next-line no-param-reassign
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

let redirectingToLogin = false;

// Handle 401 responses at the module level so all calls through axiosPrivate
// (including direct usage in APIServices) redirect to login on expired token.
axiosPrivate.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error?.response?.status === 401 && !redirectingToLogin) {
      redirectingToLogin = true;
      const authEntry = localStorage.getItem('authEntry');
      const authType = localStorage.getItem('authType');
      localStorage.removeItem('refreshToken');
      localStorage.removeItem('accessToken');
      localStorage.removeItem('customer');
      localStorage.removeItem('user');
      localStorage.removeItem('userPreferences_pageSize');
      localStorage.removeItem('customerAssetExportLogId');
      localStorage.removeItem('pkce_code_verifier');
      localStorage.removeItem('auth');
      localStorage.removeItem('authEntry');
      localStorage.removeItem('authType');
      localStorage.setItem('lastLocation', window.location.pathname);
      if (authEntry === 'myncr-internal' || authType === 'internal') {
        localStorage.setItem('authType', 'internal');
        window.location.href = '/auth/internal';
      } else if (authEntry === 'myncr-external' || authType === 'external') {
        localStorage.setItem('authType', 'external');
        window.location.href = '/auth/external';
      } else {
        window.location.href = '/';
      }
      return new Promise(() => {});
    }
    return Promise.reject(error);
  }
);
