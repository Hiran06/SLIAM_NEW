import React, { useEffect, useRef } from 'react';

import { QuestionCircleFilled } from '@ant-design/icons';
import { FloatButton, Popover, Spin } from 'antd';
import { useNavigate } from 'react-router-dom';

import Logo from '../../assets/images/ncr_atleos_lg_rgb_wht_rev.png';
import './Login.scss';
import useAuth from '../../hooks/useAuth';
import useAzureB2C from '../../hooks/useAzureB2C';
import { removeSession } from '../../utils/helpers';
import { RequiredHelp } from '../comman/RequiredHelp';

const MyNCRExternalAuth = () => {
  const authFetching = useRef(false);
  const userInfoFetching = useRef(false);
  const appRedirect = useRef(false);
  const { auth, setAuth } = useAuth() || {};
  const navigate = useNavigate();

  const urlParams = new URLSearchParams(window.location.search);
  const action = urlParams.get('action') || '';
  const { isFetchingUserInfo, contextHolder, handleLogin, code } =
    useAzureB2C();

  useEffect(() => {
    if (action === 'logout') return;
    authFetching.current = true;
    if (code) return;
    handleLogin();
  }, [code]);

  useEffect(() => {
    if (action === 'logout') return;
    if (isFetchingUserInfo) {
      authFetching.current = false;
      userInfoFetching.current = true;
    }
  }, [action, isFetchingUserInfo]);

  useEffect(() => {
    if (action === 'logout') return;
    if (auth && auth.user) {
      userInfoFetching.current = false;
      appRedirect.current = true;
      setTimeout(() => {
        if (auth.roles.includes('ncr-client')) {
          navigate('/asset-list');
        }
      }, 2000);
    }
  }, [auth]);

  useEffect(() => {
    if (action === 'logout') {
      removeSession();
    }
  }, [action]);

  return (
    <>
      {contextHolder}
      <div className="bg-cover bg-darkgreen bg-ncr-brand-light-teal flex flex-col w-full h-screen overflow-hidden overscroll-none relative">
        <div className="flex-grow flex flex-col items-center justify-center login-page text-white">
          <img src={Logo} alt="NCR Logo" className="w-auto h-16" />
          <div className="p-4 rounded-md">
            {authFetching.current && (
              <div className="flex items-center gap-4">
                <Spin classNames={{ root: 'splash-screen' }} />
                <p>Authenticating...</p>
              </div>
            )}
            {userInfoFetching.current && (
              <div className="flex items-center gap-4">
                <Spin classNames={{ root: 'splash-screen' }} />
                <p>Fetching User Info...</p>
              </div>
            )}
            {appRedirect.current && (
              <div className="flex items-center gap-4">
                <Spin classNames={{ root: 'splash-screen' }} />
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

export default MyNCRExternalAuth;
