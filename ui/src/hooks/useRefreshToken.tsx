import { useState } from 'react';

import { Modal, notification } from 'antd';
import Cookies from 'js-cookie';
import jwt from 'jwt-decode';
import { useQueryClient } from 'react-query';

import useAuth from './useAuth';
import useLogout from './useLogout';
import { axiosDefault } from '../api/axios';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const useRefreshToken = () => {
  const { setAuth } = useAuth();

  const logout = useLogout();

  const refresh = async () => {
    try {
      const response = await axiosDefault({
        method: 'POST',
        url: '/refreshAccessToken',
        data: { refreshToken: sessionStorage.getItem('refreshToken') },
      });
      const accessToken = response?.data?.access_token;
      const refreshToken = response?.data?.refresh_token;
      const decodedUser = jwt(accessToken);
      const roles = (decodedUser as any)?.realm_access.roles;
      setAuth({
        accessToken,
        refreshToken,
        roles,
      });
      return response.data.access_token;
    } catch (error) {
      logout();
      console.error('Your refresh token has expired. Please login again.');
      return error;
    }
  };
  return refresh;
};

export default useRefreshToken;
