import React, { useEffect, useRef, useState } from 'react';

import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { Button, Divider, Form, Input } from 'antd';
import { useNavigate } from 'react-router-dom';

import Logo from '../../assets/images/ncr-black-logo.svg';
import smallLogo from '../../assets/images/ncr-green-logo-small.png';
import './Login.scss';
import Register from '../Register/Register';

const Login = () => {
  const userRef = useRef<any>(null);
  const errRef = useRef<HTMLParagraphElement>(null);
  const navigate = useNavigate();
  const [showRegister, setShowRegister] = useState<boolean>(false);

  const [username, setUsername] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  const [errMsg, setErrMsg] = useState<string>('');
  const [loading, setLoading] = useState<boolean>(false);

  useEffect(() => {
    const userInputNode = userRef.current;
    userInputNode?.focus();
  }, []);

  useEffect(() => {
    setErrMsg('');
  }, [username, password]);

  const handleSubmit = async () => {
    setLoading(true);
    // check if username ends with @ncr.com
    if (/@ncr.com\s*$/.test(username)) {
      navigate('/ncr');
    } else {
      sessionStorage.setItem(
        'customer',
        '9cf16606-b322-4a92-9427-2ab221dc80d0'
      );
      navigate('/dashboard');
    }
  };

  const handleRegister = (value: boolean) => {
    setShowRegister(value);
  };

  return (
    <div className="login-page">
      <div className="logo">
        <img src={Logo} alt="NCR Logo" className="w-[8rem]" />
      </div>

      <div className="container">
        {showRegister ? (
          <Register backToLogin={handleRegister} />
        ) : (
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
            <div className="no-account">
              <Divider>or</Divider>

              <Button
                onClick={() => setShowRegister(true)}
                type="default"
                size="large"
                className="w-full"
              >
                Register
              </Button>
            </div>
          </div>
        )}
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
