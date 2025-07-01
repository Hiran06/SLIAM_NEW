import { useEffect, useState } from 'react';

import { useMsal } from '@azure/msal-react';
import { notification } from 'antd';
import jwt from 'jwt-decode';
import { useLocation } from 'react-router-dom';

import useAuth from './useAuth';
import useLogout from './useLogout';
import UserServices from '../APIServices/UserServices';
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
  const location = useLocation();
  const logout = useLogout();

  const refresh = async () => {
    try {
      await instance.initialize();
      const accounts = instance.getAllAccounts();
      if (accounts.length === 0) {
        throw new Error('No accounts found');
      }

      const response = await instance.acquireTokenSilent({
        ...loginRequest,
        account: accounts[0],
      });

      const { accessToken, idTokenClaims } = response as {
        accessToken: string;
        idTokenClaims: CustomIdTokenClaims;
      };
      sessionStorage.setItem('accessToken', accessToken || '');

      /* const user = await UserServices.getUser();
      sessionStorage.setItem('user', JSON.stringify(user));
      const roles = user.roles || [];
      const hasRequiredRole = roles.some((role) =>
        REQUIRED_ROLES.includes(role)
      );
      if (!hasRequiredRole) {
        notification.open({
          message: 'Access Denied',
          key: 'access-denied',
          type: 'warning',
          duration: 10000,
          description: 'Access Denied.',
        });
      } */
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
