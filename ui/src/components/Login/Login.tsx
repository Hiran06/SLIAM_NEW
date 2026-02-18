import React from 'react';

import { QuestionCircleFilled } from '@ant-design/icons';
import { FloatButton, notification, Popover } from 'antd';

import ExternalAuth from './ExternalAuth';
import InternalAuth from './InternalAuth';
import Logo from '../../assets/images/ncr_atleos_lg_rgb_wht_rev.png';
import './Login.scss';
import { RequiredHelp } from '../comman/RequiredHelp';

const Login = () => {
  const [_, contextHolder] = notification.useNotification();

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
              Welcome to NCR Atleos Intelligent Asset Manager
            </h1>
            <div className="flex flex-col gap-4">
              <InternalAuth />
              <ExternalAuth />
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
      </div>
    </>
  );
};

export default Login;
