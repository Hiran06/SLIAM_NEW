import { useEffect } from 'react';

import { useNavigate } from 'react-router-dom';

import useAuth from './useAuth';
import useLogout from './useLogout';
import useRefreshToken from './useRefreshToken';
import { axiosPrivate } from '../api/axios';
import { removeSession } from '../utils/helpers';

const useAxiosPrivate = () => {
  const authData = useAuth();
  const { auth } = authData || {}; // Handle null authData

  useEffect(() => {
    const requestIntercept = axiosPrivate.interceptors.request.use(
      (config: any) => {
        if (!config.headers.Authorization) {
          config.headers.Authorization = `Bearer ${auth?.accessToken}`;
        }
        return config;
      },
      (error: any) => Promise.reject(error)
    );

    const responseIntercept = axiosPrivate.interceptors.response.use(
      (response: any) => response,
      async (error: any) => {
        const prevRequest = error?.config;

        if (
          error?.response?.status === 401 &&
          prevRequest &&
          !prevRequest.sent
        ) {
          removeSession();
          window.location.reload();
          return axiosPrivate(prevRequest);
        }
        return Promise.reject(error);
      }
    );

    return () => {
      axiosPrivate.interceptors.request.eject(requestIntercept);
      axiosPrivate.interceptors.response.eject(responseIntercept);
    };
  }, [auth]);

  return axiosPrivate;
};

export default useAxiosPrivate;
