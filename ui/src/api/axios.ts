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
