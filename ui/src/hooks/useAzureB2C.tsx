import React, { useEffect, useRef } from 'react';

import { useQuery } from '@tanstack/react-query';
import { notification } from 'antd';
import { useNavigate } from 'react-router-dom';

import { useTokenExchange } from './mutations/auth/useTokenExchange';
import useAuth from './useAuth';
import UserServices from '../APIServices/UserServices';
import { REQUIRED_ROLES } from '../utils/authConfig';
import { generateLoginURL } from '../utils/helpers';
import { NotificationType } from '../utils/types';

interface LoginResponse {
  code: string;
  pkceCodeVerifier: string;
}

const useAzureB2C = () => {
  const [api, contextHolder] = notification.useNotification();
  const tokenExchange = useTokenExchange();
  const navigate = useNavigate();
  const authData = useAuth();
  const { auth, setAuth } = authData || {};
  const [loginResponse, setLoginResponse] = React.useState<LoginResponse>();
  // const [isProcessingToken, setIsProcessingToken] = React.useState(false);

  const isProcessingTokenRef = useRef(false);
  const hasProcessedTokenRef = useRef(false);

  const urlParams = new URLSearchParams(window.location.search);
  const code = urlParams.get('code');

  const path = window.location.pathname.split('/').pop();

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

  const {
    data: userInfo,
    refetch: refetchUserInfo,
    isFetching: isFetchingUserInfo,
  } = useQuery({
    queryKey: ['userInfo', localStorage.getItem('accessToken')],
    queryFn: () =>
      UserServices.getUser(localStorage.getItem('accessToken') || ''),
    enabled: !!localStorage.getItem('accessToken'),
  });

  const handleLogin = async () => {
    try {
      if (path) {
        localStorage.setItem('authEntry', 'myncr-external');
      }
      const url = await generateLoginURL(path || '');
      window.location.href = url;
    } catch (e) {
      localStorage.removeItem('authEntry');
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Error Accessing Microsoft Azure B2C.'
      );
    }
  };

  useEffect(() => {
    if (code) {
      hasProcessedTokenRef.current = false; // Reset when new code is received
      setLoginResponse({
        code,
        pkceCodeVerifier: localStorage.getItem('pkce_code_verifier') || '',
      } as LoginResponse);
    }
  }, [code]);

  useEffect(() => {
    if (
      loginResponse?.code &&
      loginResponse?.pkceCodeVerifier &&
      !isProcessingTokenRef.current &&
      !hasProcessedTokenRef.current
    ) {
      hasProcessedTokenRef.current = true;
      isProcessingTokenRef.current = true;

      tokenExchange.mutate(
        {
          code: loginResponse.code,
          codeVerifier: loginResponse.pkceCodeVerifier,
          redirectUri: import.meta.env.VITE_APP_AZUREAD_B2C_REDIRECT_URL,
        },
        {
          onSuccess: async (response: any) => {
            const accessToken = response?.data?.access_token;
            if (accessToken) {
              localStorage.setItem('accessToken', accessToken);
              try {
                refetchUserInfo();
              } catch (error) {
                openNotificationWithIcon(
                  'error',
                  'Error Fetching User Info',
                  'There was an error fetching your user information.'
                );
              }
            } else {
              openNotificationWithIcon(
                'error',
                'Login Failed',
                'Access token or ID token is missing in the response.'
              );
            }
            isProcessingTokenRef.current = false;
          },
          onError: (error: any) => {
            openNotificationWithIcon(
              'error',
              'Login Failed',
              error?.message || 'An error occurred during login.'
            );
            isProcessingTokenRef.current = false;
          },
        }
      );
    }
  }, [
    loginResponse?.code,
    loginResponse?.pkceCodeVerifier,
    isProcessingTokenRef.current,
  ]);

  useEffect(() => {
    if (!isFetchingUserInfo && userInfo) {
      localStorage.setItem('user', JSON.stringify(userInfo));
      const roles = userInfo?.roles || [];
      const isAuthorized = roles.some((role: string) =>
        REQUIRED_ROLES.includes(role)
      );
      if (isAuthorized) {
        setAuth?.({
          user: userInfo,
          roles,
          accessToken: localStorage.getItem('accessToken') || '',
        });
        openNotificationWithIcon(
          'success',
          'Login Successful',
          'You have been logged in successfully.'
        );
        localStorage.removeItem('pkce_code_verifier');
      } else {
        openNotificationWithIcon(
          'error',
          'Unauthorized',
          'You do not have the required permissions to access this application.'
        );
      }
    }
  }, [userInfo]);

  return {
    isFetchingUserInfo,
    tokenExchange,
    isProcessingToken: isProcessingTokenRef.current,
    contextHolder,
    handleLogin,
    code,
  };
};

export default useAzureB2C;
