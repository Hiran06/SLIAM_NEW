import React, { useEffect, useRef } from 'react';

import { QuestionCircleFilled } from '@ant-design/icons';
import { BrowserAuthError } from '@azure/msal-browser';
import { useIsAuthenticated, useMsal } from '@azure/msal-react';
import { useQuery } from '@tanstack/react-query';
import { FloatButton, notification, Popover, Spin } from 'antd';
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
import { removeSession } from '../../utils/helpers';
import { NotificationType } from '../../utils/types';
import { RequiredHelp } from '../comman/RequiredHelp';

const MyNCRInternalAuth = () => {
  const navigate = useNavigate();
  const { instance } = useMsal();
  const isAuthenticated = useIsAuthenticated();
  const authData = useAuth();
  const { setAuth } = authData || {}; // Handle null authData

  const [api, contextHolder] = notification.useNotification();

  const authFetching = useRef(false);
  const userInfoFetching = useRef(false);
  const appRedirect = useRef(false);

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
      authFetching.current = true;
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
      authFetching.current = false;
      userInfoFetching.current = true;
      localStorage.setItem('authType', 'internal');
    } catch (error) {
      authFetching.current = false;
      if (action === 'logout') return;
      if (localStorage.getItem('authType') === 'internal') return;
      localStorage.setItem('authType', 'internal');
    }
  };

  useEffect(() => {
    if (localStorage.getItem('testRunner')) return;
    if (authType === 'internal') return;
    fetchAuth();
  }, []);

  useEffect(() => {
    if (authFetching.current === false && action !== 'logout') {
      refetchUserInfo();
    }
  }, [action, authFetching]);

  useEffect(() => {
    if (action === 'logout') {
      removeSession();
    }
  }, [action]);

  useEffect(() => {
    if (!isAuthenticated && !localStorage.getItem('testRunner')) return;
    if (!isFetchingUserInfo && userInfo) {
      localStorage.setItem('authEntry', 'myncr-internal');
      localStorage.setItem('user', JSON.stringify(userInfo));
      localStorage.setItem('authType', 'internal');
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

        authFetching.current = false;
        userInfoFetching.current = false;
        appRedirect.current = true;

        setTimeout(() => {
          appRedirect.current = false;
          try {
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
        userInfoFetching.current = false;
      }
    }
  }, [userInfo]);

  // show popup
  const handleLogin = async () => {
    try {
      if (authFetching.current) return;
      authFetching.current = true;
      await instance.initialize();
      await instance.clearCache();
      const itemKey = 'msal.interaction.status';
      if (sessionStorage.getItem(itemKey)) {
        sessionStorage.removeItem(itemKey);
      }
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
    } catch (e: BrowserAuthError | any) {
      authFetching.current = false;
      if (e instanceof BrowserAuthError && e.errorCode === 'user_cancelled') {
        openNotificationWithIcon(
          'error',
          e?.errorCode.split('_').join(' ').toUpperCase() ||
            'Something went wrong',
          e?.errorMessage || 'Error during login. Please try again.'
        );
      }
    }
  };

  // if user session has expired
  useEffect(() => {
    if (authType === '') return;
    if (authType !== 'internal') return;
    if (authType === 'internal' && !isAuthenticated && action !== 'logout') {
      handleLogin();
    }
  }, [authType]);

  return (
    <>
      {contextHolder}
      <div className="bg-cover bg-darkgreen bg-ncr-brand-light-teal flex flex-col w-full h-screen overflow-hidden overscroll-none relative">
        <div className="flex-grow flex flex-col items-center justify-center login-page text-white">
          <img src={Logo} alt="NCR Logo" className="w-auto h-16" />
          <p>Intelligent Asset Manager</p>
          <div className="p-4 rounded-md">
            {authFetching.current && (
              <div className="flex items-center gap-4">
                <Spin wrapperClassName="splash-screen" />
                <p>Authenticating...</p>
              </div>
            )}
            {userInfoFetching.current && (
              <div className="flex items-center gap-4">
                <Spin wrapperClassName="splash-screen" />
                <p>Fetching User Info...</p>
              </div>
            )}
            {appRedirect.current && (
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
      <Popover content={<RequiredHelp page="login" />} placement="topLeft">
        <FloatButton
          icon={<QuestionCircleFilled className="text-ncr-brand-dark-teal" />}
          type="default"
          style={{ insetInlineEnd: 24 }}
          shape="circle"
        />
      </Popover>
    </>
  );
};

export default MyNCRInternalAuth;
