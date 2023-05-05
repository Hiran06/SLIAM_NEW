import axios from 'axios';

export const BASE_URL = `${process.env.REACT_APP_API_URL}`;

const TOKEN = sessionStorage.getItem('refreshToken');

export const axiosDefault = axios.create({
  baseURL: BASE_URL,
  headers: { 'Content-Type': 'application/json' },
});

export const axiosMultipart = axios.create({
  baseURL: BASE_URL,
  headers: {
    'Content-Type': 'multipart/form-data text/any',
    Authorization: `Bearer ${TOKEN}`,
  },
  withCredentials: true,
});

export const axiosPrivate = axios.create({
  baseURL: BASE_URL,
  headers: {
    'Content-Type': 'application/json',
    Authorization: `Bearer ${TOKEN}`,
  },
  withCredentials: true,
});
