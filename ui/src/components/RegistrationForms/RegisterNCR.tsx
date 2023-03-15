import React, { useEffect, useRef, useState } from 'react';

import { UserOutlined, LockOutlined } from '@ant-design/icons';
import { Button, Divider, Form, Input } from 'antd';

interface Props {
  backToLogin: (value: boolean) => void;
  handleSubmit: (value: any) => void;
  loading: boolean;
  setUser: (value: any) => void;
}

const RegisterNCR: React.FC<Props> = ({
  backToLogin,
  handleSubmit,
  loading,
  setUser,
}) => {
  const userRef = useRef<any>(null);
  const errRef = useRef<HTMLParagraphElement>(null);

  const [username, setUsername] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  const [confirmPassword, setConfirmPassword] = useState<string>('');
  const [errMsg, setErrMsg] = useState<string>('');

  useEffect(() => {
    setErrMsg('');
  }, [username, password]);

  return (
    <div className="form slide-fwd-center">
      <h1 className="text-2xl font-bold mb-4 text-center">
        Register as an NCR Employee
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
          rules={[{ required: true, message: 'Please input your username' }]}
        >
          <Input
            placeholder="Enter your NCR Employee Account"
            prefix={<UserOutlined className="text-ncr-darker" />}
            size="large"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            ref={userRef}
          />
        </Form.Item>

        <Form.Item
          rules={[{ required: true, message: 'Please input your password' }]}
        >
          <Input.Password
            placeholder="Enter password"
            prefix={<LockOutlined className="text-ncr-darker" />}
            size="large"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </Form.Item>
        <Form.Item
          rules={[{ required: true, message: 'Please input your password' }]}
        >
          <Input.Password
            placeholder="Confirm password"
            prefix={<LockOutlined className="text-ncr-darker" />}
            size="large"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
          />
        </Form.Item>

        <Form.Item className="mb-0">
          <Button
            type="primary"
            htmlType="submit"
            size="large"
            className="w-full"
            loading={loading}
          >
            Register
          </Button>
        </Form.Item>
      </Form>
      <Divider>or</Divider>
      <Button
        type="default"
        onClick={() => backToLogin(false)}
        size="large"
        className="w-full"
      >
        Back to Login
      </Button>
    </div>
  );
};

export default RegisterNCR;
