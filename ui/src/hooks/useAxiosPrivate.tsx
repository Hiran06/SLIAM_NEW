import { useEffect } from 'react';

import useAuth from './useAuth';
import { axiosPrivate } from '../api/axios';

const useAxiosPrivate = () => {
  const authData = useAuth();
  const { auth } = authData || {}; // Handle null authData

  useEffect(() => {
    const requestIntercept = axiosPrivate.interceptors.request.use(
      (config: any) => ({
        ...config,
        headers: {
          ...config.headers,
          Authorization:
            config.headers.Authorization ?? `Bearer ${auth?.accessToken}`,
        },
      }),
      (error: any) => Promise.reject(error)
    );

    return () => {
      axiosPrivate.interceptors.request.eject(requestIntercept);
    };
  }, [auth]);

  return axiosPrivate;
};

export default useAxiosPrivate;
