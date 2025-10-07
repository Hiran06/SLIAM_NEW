import React from 'react';

import { notification, Spin } from 'antd';

import Logo from '../../assets/images/ncr_atleos_lg_rgb_wht_rev.png';
import './Login.scss';
import useAuth from '../../hooks/useAuth';
import { CustomIdTokenClaims } from '../../utils/authConfig';
import { NotificationType } from '../../utils/types';

interface LoginResponse {
  accessToken: string;
  idTokenClaims: CustomIdTokenClaims;
}

const MyNCRExternalAuth = () => {
  const authData = useAuth();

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

  setTimeout(() => {
    changeLoadingState();
  }, 3000);

  setTimeout(() => {
    changeLoadingState();
  }, 6000);

  setTimeout(() => {
    changeLoadingState();
  }, 9000);

  return (
    <>
      {contextHolder}
      <div className="bg-cover bg-darkgreen bg-ncr-brand-light-teal flex flex-col w-full h-screen overflow-hidden overscroll-none relative">
        <div className="absolute top-2 left-4 w-full">
          <img src={Logo} alt="NCR Logo" className="w-auto h-16" />
        </div>
        <div className="flex-grow flex items-center justify-center login-page text-white">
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

export default MyNCRExternalAuth;
