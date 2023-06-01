import { notification } from 'antd';
import Cookies from 'js-cookie';
import jwt from 'jwt-decode';
import { useQueryClient } from 'react-query';

import useAuth from './useAuth';
import useLogout from './useLogout';
import { axiosDefault } from '../api/axios';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const useRefreshToken = () => {
  const { setAuth, auth } = useAuth();
  const logout = useLogout();
  const queryClient = useQueryClient();
  const [api, contextHolder] = notification.useNotification();

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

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
      console.error('Your refresh token has expired. Please login again.');
      logout();
      return error;
    }
  };
  return refresh;
};

export default useRefreshToken;
