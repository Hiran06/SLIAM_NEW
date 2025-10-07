import React, { useEffect } from 'react';

import { useMsal } from '@azure/msal-react';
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
  const { instance } = useMsal();
  const authData = useAuth();
  const { setAuth } = authData || {}; // Handle null authData

  const [api, contextHolder] = notification.useNotification();

  const [authFetching, setAuthFetching] = React.useState(true);
  const [userInfoFetching, setUserInfoFetching] = React.useState(false);
  const [mcnFetching, setMcnFetching] = React.useState(false);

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

  const changeLoadingState = () => {
    if (authFetching === true) {
      setAuthFetching(false);
      return;
    }
    if (userInfoFetching === true) {
      setUserInfoFetching(false);
      return;
    }
    if (mcnFetching === true) {
      setMcnFetching(false);
    }
  };

  const fetchAuth = async () => {
    try {
      setAuthFetching(true);
      await instance.initialize();
      const accounts = instance.getAllAccounts();
      if (accounts.length === 0) {
        throw new Error('No accounts found');
      }

      const response = await instance.acquireTokenSilent({
        ...loginRequest,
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
      openNotificationWithIcon(
        'warning',
        'Session Expired',
        'Your session has expired. Please login again.'
      );
    }
  };

  useEffect(() => {
    fetchAuth();
  }, []);

  useEffect(() => {
    if (authFetching === false) {
      refetchUserInfo();
    }
  }, [userInfoFetching]);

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
        setUserInfoFetching(false);
        if (roles.includes('ncr-admin') || roles.includes('ncr-user')) {
          navigate('/ncr');
        } else {
          navigate('/asset-list');
        }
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
            {mcnFetching && (
              <div className="flex items-center gap-4">
                <Spin wrapperClassName="splash-screen" />
                <p>Fetching MCN Info...</p>
              </div>
            )}
          </div>
        </div>
      </div>
    </>
  );
};

export default MyNCRInternalAuth;
