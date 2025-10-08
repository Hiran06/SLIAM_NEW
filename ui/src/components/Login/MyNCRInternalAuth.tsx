import React, { useEffect } from 'react';

import { InteractionStatus } from '@azure/msal-browser';
import { useIsAuthenticated, useMsal } from '@azure/msal-react';
import { useQuery } from '@tanstack/react-query';
import { notification, Spin } from 'antd';
import { useNavigate } from 'react-router-dom';

import { axiosPrivate } from '../../api/axios';
import UserServices from '../../APIServices/UserServices';
import Logo from '../../assets/images/ncr_atleos_lg_rgb_wht_rev.png';
import './Login.scss';
import useAuth from '../../hooks/useAuth';
import {
  CustomIdTokenClaims,
  loginRequest,
  REQUIRED_ROLES,
} from '../../utils/authConfig';
import { NotificationType } from '../../utils/types';

const MyNCRInternalAuth = () => {
  const navigate = useNavigate();
  const { instance, inProgress } = useMsal();
  const isAuthenticated = useIsAuthenticated();
  const authData = useAuth();
  const { setAuth } = authData || {}; // Handle null authData

  const [api, contextHolder] = notification.useNotification();

  const [authFetching, setAuthFetching] = React.useState(true);
  const [userInfoFetching, setUserInfoFetching] = React.useState(false);
  const [appRedirect, setAppRedirect] = React.useState(false);
  const authType = localStorage.getItem('authType') || '';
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

  const fetchAuth = async () => {
    try {
      await instance.initialize();
      setAuthFetching(true);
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
      setAuthFetching(false);
      setUserInfoFetching(true);
    } catch (error) {
      setAuthFetching(false);
      if (action === 'logout') return;
      localStorage.setItem('authType', 'internal');
      window.location.reload();
    }
  };

  useEffect(() => {
    if (authType === 'internal') return;
    fetchAuth();
  }, []);

  useEffect(() => {
    if (authFetching === false) {
      refetchUserInfo();
    }
  }, [userInfoFetching]);

  useEffect(() => {
    if (!isAuthenticated) return;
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
        setAuthFetching(false);
        setUserInfoFetching(false);
        setAppRedirect(true);
        setTimeout(() => {
          setAppRedirect(false);
          try {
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
        }, 2000);
      } else {
        openNotificationWithIcon(
          'error',
          'Unauthorized',
          'You do not have the required permissions to access this application.'
        );
        setUserInfoFetching(false);
      }
    }
  }, [userInfo]);

  // show popup
  const handleLogin = async () => {
    try {
      await instance.initialize();
      await instance.clearCache();
      const response: {
        accessToken: string;
        idTokenClaims: CustomIdTokenClaims;
      } = await instance.acquireTokenPopup(loginRequest.internal);
      axiosPrivate.defaults.headers.common.Authorization = `Bearer ${response.accessToken}`;
      localStorage.setItem('accessToken', response.accessToken || '');
      setAuth((prevState: any) => {
        return {
          ...prevState,
          accessToken: response.accessToken,
        };
      });
    } catch (e) {
      setAuthFetching(false);
      localStorage.removeItem('authType');
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Error Accessing Microsoft Azure AD.'
      );
    }
  };

  // if user session has expired
  useEffect(() => {
    if (authType === '') return;
    if (authType !== 'internal') return;
    if (authType === 'internal' && !isAuthenticated) {
      handleLogin();
    }
  }, [authType]);

  return (
    <>
      {contextHolder}
      <div className="bg-cover bg-darkgreen bg-ncr-brand-light-teal flex flex-col w-full h-screen overflow-hidden overscroll-none relative">
        <div className="flex-grow flex flex-col items-center justify-center login-page text-white">
          <img src={Logo} alt="NCR Logo" className="w-auto h-16" />
          <div className="p-4 rounded-md">
            {authFetching && (
              <div className="flex items-center gap-4">
                <Spin wrapperClassName="splash-screen" />
                <p>Authenticating...</p>
              </div>
            )}
            {userInfoFetching && (
              <div className="flex items-center gap-4">
                <Spin wrapperClassName="splash-screen" />
                <p>Fetching User Info...</p>
              </div>
            )}
            {appRedirect && (
              <div className="flex items-center gap-4">
                <Spin wrapperClassName="splash-screen" />
                <p>Redirecting...</p>
              </div>
            )}
            {action === 'logout' && (
              <div className="flex flex-col items-center gap-4">
                <p>You have successfully logged out.</p>
                <p>
                  To access the application again click the link from MyNCR
                  portal
                </p>
              </div>
            )}
          </div>
        </div>
      </div>
    </>
  );
};

export default MyNCRInternalAuth;
