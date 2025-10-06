import React from 'react';

import { QuestionCircleFilled } from '@ant-design/icons';
import { InteractionStatus } from '@azure/msal-browser';
import { useMsal } from '@azure/msal-react';
import { Button, FloatButton, notification, Popover } from 'antd';
import { useNavigate } from 'react-router-dom';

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
import { RequiredHelp } from '../comman/RequiredHelp';

interface LoginResponse {
  accessToken: string;
  idTokenClaims: CustomIdTokenClaims;
}

const Login = () => {
  const navigate = useNavigate();
  const authData = useAuth();
  const { auth, setAuth } = authData || {};
  const [loginResponse, setLoginResponse] = React.useState<LoginResponse>();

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

  const { instance, inProgress } = useMsal();

  const handleRedirect = async () => {
    try {
      const { accessToken, idTokenClaims } = loginResponse as LoginResponse;
      localStorage.setItem('accessToken', accessToken || '');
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

      if (roles.includes('ncr-admin') || roles.includes('ncr-user')) {
        navigate('/ncr');
      } else {
        navigate('/asset-list');
      }
    } catch (error) {
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Error redirecting after login.'
      );
    }
  };

  const handleRedirectAlreadyLoggedIn = async () => {
    try {
      const { accessToken, roles } = auth;
      if (roles.includes('ncr-admin') || roles.includes('ncr-user')) {
        navigate('/ncr');
      } else {
        navigate('/asset-list');
      }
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
      } = await instance.acquireTokenPopup(loginRequest);
      setLoginResponse(response);
    } catch (e) {
      openNotificationWithIcon(
        'error',
        'Something went wrong',
        'Error Accessing Microsoft Azure AD.'
      );
    }
  };

  return (
    <>
      {contextHolder}
      <div className="bg-cover bg-darkgreen bg-ncr-brand-light-teal flex flex-col w-full h-screen overflow-hidden overscroll-none relative">
        <div className="absolute top-2 left-4 w-full">
          <img src={Logo} alt="NCR Logo" className="w-auto h-16" />
        </div>
        <div className="flex-grow flex items-center justify-center login-page">
          <div className="form">
            <h1 className="text-xl text-ncr-brand-dark-teal font-bold mb-4 text-center">
              Welcome to SLiAM
            </h1>
            <Button
              type="primary"
              htmlType="submit"
              size="large"
              className="w-full"
              loading={
                inProgress === InteractionStatus.Login ||
                (loginResponse && !loginResponse.accessToken)
              }
              onClick={() => handleLogin()}
            >
              Sign In
            </Button>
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
      </div>
    </>
  );
};

export default Login;
