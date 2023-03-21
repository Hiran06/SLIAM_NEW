import React, { useEffect, useRef, useState } from 'react';

import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { Button, Divider, Form, Input } from 'antd';
import { useNavigate } from 'react-router-dom';

import AuthServices from '../../APIServices/AuthServices';
import Logo from '../../assets/images/ncr-black-logo.svg';
import smallLogo from '../../assets/images/ncr-green-logo-small.png';
import './Login.scss';

const Login = () => {
  const userRef = useRef<any>(null);
  const errRef = useRef<HTMLParagraphElement>(null);
  const navigate = useNavigate();
  const [showRegister, setShowRegister] = useState<boolean>(false);

  const [username, setUsername] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  const [errMsg, setErrMsg] = useState<string>('');
  const [loading, setLoading] = useState<boolean>(false);
  const [isError, setIsError] = useState<boolean>(false);

  useEffect(() => {
    const userInputNode = userRef.current;
    userInputNode?.focus();
  }, []);

  useEffect(() => {
    setErrMsg('');
  }, [username, password]);

  const formValidation = () => {
    if (!username) {
      setErrMsg('Please enter your username');
      setIsError(true);
      errRef.current?.focus();
      return false;
    }
    if (!password) {
      setErrMsg('Please enter your password');
      setIsError(true);
      errRef.current?.focus();
      return false;
    }
    return true;
  };

  const handleSubmit = async () => {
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
      setLoading(false);
      if (response.status === 200) {
        sessionStorage.setItem('token', response.data.access_token);
        navigate('ncr');
      }
    } catch (error: any) {
      setLoading(false);
      if (error.response.status === 401) {
        setIsError(true);
        setErrMsg('Please check your username and password are correct');
      } else {
        setIsError(true);
        setErrMsg('Something went wrong, please try again later');
      }
      errRef.current?.focus();
    }
  };

  return (
    <div className="login-page">
      <div className="logo">
        <img src={Logo} alt="NCR Logo" className="w-[8rem]" />
      </div>

      <div className="container">
        <div className="form">
          <h1 className="text-2xl font-bold mb-4 text-center">
            Welcome to SLiAM
          </h1>
          <p
            ref={errRef}
            className={errMsg ? 'text-red-400' : 'hidden'}
            aria-live="assertive"
          >
            {errMsg}
          </p>
          <Form name="basic" autoComplete="off" onFinish={handleSubmit}>
            <Form.Item
              rules={[
                { required: true, message: 'Please input your username' },
              ]}
            >
              <Input
                placeholder="Your username"
                prefix={<UserOutlined className="text-ncr-darker" />}
                size="large"
                status={isError ? 'error' : ''}
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                ref={userRef}
              />
            </Form.Item>

            <Form.Item
              rules={[
                { required: true, message: 'Please input your password' },
              ]}
            >
              <Input.Password
                placeholder="Your password"
                prefix={<LockOutlined className="text-ncr-darker" />}
                size="large"
                status={isError ? 'error' : ''}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </Form.Item>

            <Form.Item>
              <Button type="link" className="block ml-auto mb-4">
                Forgot password?
              </Button>
            </Form.Item>

            <Form.Item className="mb-0">
              <Button
                type="primary"
                htmlType="submit"
                size="large"
                className="w-full"
                loading={loading}
              >
                Login
              </Button>
            </Form.Item>
          </Form>
        </div>
      </div>
      <div className="banner-container">
        <img src={smallLogo} alt="" className="logo-banner" />
        <div className="banner-content">
          <h1>Transform, connect and run your technology platform.</h1>
          <h2>
            We are at the center of every integration, removing complexity and
            improving the overall experience for your entire operation.
          </h2>
        </div>
      </div>
    </div>
  );
};

export default Login;
