import React, { useEffect } from 'react';

import { InteractionStatus } from '@azure/msal-browser';
import { useMsal } from '@azure/msal-react';
import { useQuery } from '@tanstack/react-query';
import { Button, notification } from 'antd';
import { useNavigate } from 'react-router-dom';

import UserServices from '../../APIServices/UserServices';
import useAuth from '../../hooks/useAuth';
import {
  CustomIdTokenClaims,
  loginRequest,
  REQUIRED_ROLES,
} from '../../utils/authConfig';
import { setMsalProviderConfig } from '../../utils/helpers';
import { NotificationType } from '../../utils/types';

interface LoginResponse {
  accessToken: string;
  idTokenClaims: CustomIdTokenClaims;
}

const InternalAuth = () => {
  const [api, contextHolder] = notification.useNotification();
  const navigate = useNavigate();
  const authData = useAuth();
  const { auth, setAuth } = authData || {};
  const [loginResponse, setLoginResponse] = React.useState<LoginResponse>();
  const authType = localStorage.getItem('authType') || '';
  const [userInfoLoader, setUserInfoLoader] = React.useState(false);
  const urlParams = new URLSearchParams(window.location.search);
  const action = urlParams.get('action') || '';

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

  const { instance, inProgress } = useMsal();

  const handleRedirect = async () => {
    try {
      const { accessToken, idTokenClaims } = loginResponse as LoginResponse;
      localStorage.setItem('accessToken', accessToken || '');
      setUserInfoLoader(true);
      const user = await UserServices.getUser(accessToken);
      localStorage.setItem('user', JSON.stringify(user));
      const roles = user.roles || [];
      const hasRequiredRole = roles.some((role) =>
        REQUIRED_ROLES.includes(role)
      );
      if (!hasRequiredRole) {
        openNotificationWithIcon(
          'error',
          'Access Denied',
          'You do not have the required roles to access this application.'
        );
      }
      setAuth({
        username: idTokenClaims.preferred_username,
        roles,
        accessToken,
      });
      setUserInfoLoader(false);

      // for ncr customer roles
      if (roles.includes('ncr-client')) {
        navigate('/asset-list');
        return;
      }

      // for ncr user roles
      if (roles.includes('ncr-user')) {
        navigate('/ncr-user/customers');
        return;
      }

      // for ncr admin roles
      if (roles.includes('ncr-admin')) {
        navigate('/ncr');
        return;
      }

      // if no roles matched, redirect to unauthorized page
      navigate('/unauthorized');
    } catch (error) {
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Error redirecting after login.'
      );
      setUserInfoLoader(false);
    }
  };

  const handleRedirectAlreadyLoggedIn = async () => {
    if (action === 'logout') return;
    try {
      const { accessToken, roles } = auth;
      // for ncr customer roles
      if (roles.includes('ncr-client')) {
        navigate('/asset-list');
        return;
      }

      // for ncr user roles
      if (roles.includes('ncr-user')) {
        navigate('/ncr-user/customers');
        return;
      }

      // for ncr admin roles
      if (roles.includes('ncr-admin')) {
        navigate('/ncr');
        return;
      }

      // if no roles matched, redirect to unauthorized page
      navigate('/unauthorized');
    } catch (error) {
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Not able to redirect to dashboard.'
      );
    }
  };

  React.useEffect(() => {
    if (loginResponse) {
      handleRedirect();
    }
  }, [loginResponse]);

  React.useEffect(() => {
    if (auth && auth.accessToken && auth.roles) {
      handleRedirectAlreadyLoggedIn();
    }
  }, [auth]);

  const handleLogin = async () => {
    try {
      await instance.initialize();
      const response: {
        accessToken: string;
        idTokenClaims: CustomIdTokenClaims;
      } = await instance.acquireTokenPopup(loginRequest.internal);
      setLoginResponse(response);
    } catch (e) {
      localStorage.removeItem('authType');
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Error Accessing Microsoft Azure AD.'
      );
    }
  };

  useEffect(() => {
    if (authType === '') return;
    if (authType !== 'internal') return;
    if (authType === 'internal' && inProgress === InteractionStatus.Startup) {
      handleLogin();
    }
  }, [authType]);

  return (
    <>
      {contextHolder}
      <Button
        type="primary"
        htmlType="submit"
        size="large"
        className="w-full"
        loading={
          authType === 'internal' &&
          (inProgress === InteractionStatus.Login ||
            (loginResponse && !loginResponse.accessToken) ||
            userInfoLoader)
        }
        onClick={() => setMsalProviderConfig('internal')}
      >
        Sign In Internal User
      </Button>
    </>
  );
};

export default InternalAuth;
