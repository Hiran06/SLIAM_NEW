import React from 'react';

import { QuestionCircleFilled } from '@ant-design/icons';
import { InteractionStatus } from '@azure/msal-browser';
import { useMsal } from '@azure/msal-react';
import { Button, FloatButton, notification, Popover } from 'antd';
import { useNavigate } from 'react-router-dom';

import { axiosPrivate } from '../../api/axios';
import UserServices from '../../APIServices/UserServices';
import Logo from '../../assets/images/ncr_atleos_lg_rgb_wht_rev.png';
import './Login.scss';
import useAuth from '../../hooks/useAuth';
import {
  CustomIdTokenClaims,
  DecodedToken,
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

  /* const handleSubmit = async () => {
    setLoading(true);
    if (!username) {
      setErrMsg('Please enter your username');
      setIsError(true);
      setLoading(false);
      errRef.current?.focus();
      return false;
    }
    if (!password) {
      setErrMsg('Please enter your password');
      setIsError(true);
      setLoading(false);
      errRef.current?.focus();
      return false;
    }
    try {
      const response = await AuthServices.loginUser({
        username,
        password,
      });
      const accessToken = response?.data?.access_token;
      const refreshToken = response?.data?.refresh_token;
      const decodedUser = jwt(accessToken);
      const roles = (decodedUser as any)?.realm_access.roles;
      const customerId = (decodedUser as any)?.customerId;
      sessionStorage.setItem('user', JSON.stringify(decodedUser));

      setAuth({
        username,
        password,
        roles,
        accessToken,
        refreshToken,
      });
      sessionStorage.setItem('accessToken', refreshToken);
      sessionStorage.setItem('refreshToken', refreshToken);
      sessionStorage.setItem('customer', customerId);
      sessionStorage.getItem('lastLocation');

      setUsername('');
      setPassword('');
      navigate('/ncr/asset-list');
      if (roles.includes('ncr-client') && roles.includes('ncr-admin')) {
        navigate('/ncr/asset-list');
        return;
      }
      // if (roles.includes('ncr-admin')) {
      //   if (sessionStorage.getItem('lastLocation') !== '') {
      //     navigate(sessionStorage.getItem('lastLocation') || '/ncr');
      //   } else {
      //     navigate('/ncr');
      //   }
      // } else if (sessionStorage.getItem('lastLocation') !== '') {
      //   navigate(sessionStorage.getItem('lastLocation') || '/dashboard');
      //   getClientById(customerId);
      // } else {
      //   navigate('/dashboard');
      // }
      if (roles.includes('ncr-admin')) {
        if (sessionStorage.getItem('lastLocation') !== '') {
          navigate(sessionStorage.getItem('lastLocation') || '/ncr');
        } else {
          navigate('/ncr');
        }
      } else if (sessionStorage.getItem('lastLocation') !== '') {
        navigate(sessionStorage.getItem('lastLocation') || '/dashboard');
        // getClientById(customerId);
      } else {
        navigate('/dashboard');
      }
    } catch (err: any) {
      console.error(err);
      if (!err?.response) {
        setErrMsg('No Server Response');
      } else if (err.response?.status === 400) {
        setErrMsg('Invalid Username or Password');
      } else if (err.response?.status === 401) {
        setErrMsg('Wrong Username or Password');
      } else {
        setErrMsg('Login Failed');
      }
      const errMsgNode = errRef.current;
      errMsgNode?.focus();
    } finally {
      setLoading(false);
    }
  }; */

  const { instance, inProgress } = useMsal();

  const setTokenHeader = async (token: string) => {
    axiosPrivate.defaults.headers.common.Authorization = `Bearer ${auth?.accessToken}`;
  };

  const handleRedirect = async () => {
    try {
      const { accessToken, idTokenClaims } = loginResponse as LoginResponse;
      await setTokenHeader(accessToken);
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
      if (roles.includes('ncr-admin')) {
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
      await setTokenHeader(accessToken as string);
      if (roles.includes('ncr-admin')) {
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
    if (auth && auth.accessToken) {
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
      /* const activeAccount = instance.getActiveAccount();
      const accounts = instance.getAllAccounts();
      if (!activeAccount && accounts.length === 0) {
        openNotificationWithIcon(
          'error',
          'Something went wrong',
          'User not logged in'
        );
      } */
      /* const { accessToken, idTokenClaims } = response as {
        accessToken: string;
        idTokenClaims: CustomIdTokenClaims;
      };
      axiosPrivate.defaults.headers.common.Authorization = `Bearer ${accessToken}`;
      sessionStorage.setItem('accessToken', accessToken || '');
      axiosPrivate.defaults.headers.common.Authorization = `Bearer ${accessToken}`;
      const user = await UserServices.getUser();
      sessionStorage.setItem('user', JSON.stringify(user));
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
      if (roles.includes('ncr-admin')) {
        if (sessionStorage.getItem('lastLocation') !== '') {
          navigate(sessionStorage.getItem('lastLocation') || '/ncr');
        } else {
          navigate('/ncr');
        }
      } else if (sessionStorage.getItem('lastLocation') !== '') {
        navigate(sessionStorage.getItem('lastLocation') || '/asset-list');
        // getClientById(customerId);
      } else {
        navigate('/asset-list');
      } */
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
        <Popover content={<RequiredHelp page="login" />}>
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
