import React, { useEffect, useRef } from 'react';

import { useQuery } from '@tanstack/react-query';
import { Button, notification } from 'antd';
import { useNavigate } from 'react-router-dom';

import UserServices from '../../APIServices/UserServices';
import { useTokenExchange } from '../../hooks/mutations/auth/useTokenExchange';
import useAuth from '../../hooks/useAuth';
import { REQUIRED_ROLES } from '../../utils/authConfig';
import {
  encodeStringBase64Url,
  encodeStringSha256,
  generateRandomString,
} from '../../utils/helpers';
import { NotificationType } from '../../utils/types';

interface LoginResponse {
  code: string;
  pkceCodeVerifier: string;
}

const ExternalAuth = () => {
  const [api, contextHolder] = notification.useNotification();
  const tokenExchange = useTokenExchange();
  const navigate = useNavigate();
  const authData = useAuth();
  const { auth, setAuth } = authData || {};
  const [loginResponse, setLoginResponse] = React.useState<LoginResponse>();
  const [isProcessingToken, setIsProcessingToken] = React.useState(false);
  const hasProcessedTokenRef = useRef(false);

  const urlParams = new URLSearchParams(window.location.search);
  const code = urlParams.get('code');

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

  const generatePkceCodes = async () => {
    const codeVerifier = generateRandomString(64);
    const hash = await encodeStringSha256(codeVerifier);
    const codeChallenge = encodeStringBase64Url(hash);
    localStorage.setItem('pkce_code_verifier', codeVerifier);
    return codeChallenge;
  };

  const generateLoginURL = async () => {
    const codeChallenge = await generatePkceCodes();
    const urlQueryParams = new URLSearchParams({
      response_type: 'code',
      client_id: import.meta.env.VITE_APP_AZUREAD_B2C_CLIENTID,
      redirect_uri: import.meta.env.VITE_APP_AZUREAD_REDIRECT_URL,
      scope: 'openid offline_access profile',
      code_challenge: codeChallenge,
      code_challenge_method: 'S256',
    });
    return `${
      import.meta.env.VITE_APP_AZUREAD_B2C_AUTHORITY
    }/oauth2/v2.0/authorize?${urlQueryParams.toString()}`;
  };

  const handleLogin = async () => {
    try {
      const url = await generateLoginURL();
      window.location.href = url;
    } catch (e) {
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
      !isProcessingToken &&
      !hasProcessedTokenRef.current
    ) {
      hasProcessedTokenRef.current = true;
      setIsProcessingToken(true);

      tokenExchange.mutate(
        {
          code: loginResponse.code,
          codeVerifier: loginResponse.pkceCodeVerifier,
          redirectUri: import.meta.env.VITE_APP_AZUREAD_REDIRECT_URL,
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
            setIsProcessingToken(false);
          },
          onError: (error: any) => {
            openNotificationWithIcon(
              'error',
              'Login Failed',
              error?.message || 'An error occurred during login.'
            );
            setIsProcessingToken(false);
          },
        }
      );
    }
  }, [loginResponse?.code, loginResponse?.pkceCodeVerifier, isProcessingToken]);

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
        // TODO: change this navigate('/');
      } else {
        openNotificationWithIcon(
          'error',
          'Unauthorized',
          'You do not have the required permissions to access this application.'
        );
      }
    }
  }, [userInfo]);

  return (
    <>
      {contextHolder}
      <Button
        type="primary"
        htmlType="submit"
        size="large"
        className="w-full"
        loading={
          isFetchingUserInfo || tokenExchange.isPending || isProcessingToken
        }
        onClick={() => handleLogin()}
      >
        Sign In External User
      </Button>
    </>
  );
};

export default ExternalAuth;
