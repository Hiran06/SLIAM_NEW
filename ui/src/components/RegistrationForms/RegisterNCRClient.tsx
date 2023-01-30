import React, { useEffect, useRef, useState } from 'react';

import { UserOutlined, LockOutlined } from '@ant-design/icons';
import { Button, Divider, Form, Input, Select } from 'antd';
import { useNavigate } from 'react-router-dom';

interface Props {
  backToLogin: (value: boolean) => void;
}

const RegisterClient: React.FC<Props> = ({ backToLogin }) => {
  const userRef = useRef<any>(null);
  const errRef = useRef<HTMLParagraphElement>(null);
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [errMsg, setErrMsg] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async () => {
    setLoading(true);
    navigate('/dashboard-ncr');
  };

  const onChange = (value: string) => {
    console.log(`selected ${value}`);
  };

  const onSearch = (value: string) => {
    console.log('search:', value);
  };

  useEffect(() => {
    setErrMsg('');
  }, [username, password]);

  return (
    <div className="form">
      <h1 className="text-2xl font-bold mb-4 text-center">
        Register as an NCR Client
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
          <Select
            showSearch
            placeholder="Select Your Company"
            optionFilterProp="children"
            onChange={onChange}
            onSearch={onSearch}
            filterOption={(input, option) =>
              (option?.label ?? '').toLowerCase().includes(input.toLowerCase())
            }
            options={[
              {
                value: 'company-1',
                label: 'Company 1',
              },
              {
                value: 'company-2',
                label: 'Company 2',
              },
              {
                value: 'company-3',
                label: 'Company 3',
              },
            ]}
          />
        </Form.Item>
        <Form.Item
          rules={[{ required: true, message: 'Please input your username' }]}
        >
          <Input
            placeholder="Enter your email address"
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
            value={password}
            onChange={(e) => setPassword(e.target.value)}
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
        loading={loading}
      >
        Back to Login
      </Button>
    </div>
  );
};

export default RegisterClient;
