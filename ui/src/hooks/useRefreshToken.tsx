import { useEffect, useState } from 'react';

import { useMsal } from '@azure/msal-react';
import { notification } from 'antd';
import jwt from 'jwt-decode';

import useAuth from './useAuth';
import { axiosPrivate } from '../api/axios';
// import useLogout from './useLogout';
// import UserServices from '../APIServices/UserServices';
import {
  CustomIdTokenClaims,
  DecodedToken,
  loginRequest,
  REQUIRED_ROLES,
} from '../utils/authConfig';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const useRefreshToken = () => {
  const { instance } = useMsal();
  const authData = useAuth();
  const { setAuth } = authData || {}; // Handle null authData
  const refresh = async () => {
    try {
      await instance.initialize();
      const accounts = instance.getAllAccounts();
      if (accounts.length === 0) {
        throw new Error('No accounts found');
      }

      const response = await instance.acquireTokenSilent({
        ...loginRequest.internal,
        account: accounts[0],
      });

      const { accessToken } = response as {
        accessToken: string;
        idTokenClaims: CustomIdTokenClaims;
      };
      axiosPrivate.defaults.headers.common.Authorization = `Bearer ${accessToken}`;
      localStorage.setItem('accessToken', accessToken || '');
      setAuth((prevState: any) => {
        return {
          ...prevState,
          accessToken,
        };
      });
      return accessToken;
    } catch (error) {
      // sessionStorage.setItem('lastLocation', location.pathname);
      // logout();
      if (authData?.accessToken) {
        notification.open({
          message: 'Session Expired',
          key: 'token-expired',
          type: 'warning',
          duration: 1000,
          description: 'Your session has expired. Please login again.',
        });
      }
    }
  };

  return refresh;
};

export default useRefreshToken;
