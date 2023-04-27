import React, { useState } from 'react';

import { UserOutlined } from '@ant-design/icons';
import {
  Row,
  Col,
  Breadcrumb,
  Card,
  Avatar,
  Button,
  Input,
  RadioChangeEvent,
  Radio,
  Menu,
  MenuProps,
  TabsProps,
  Tabs,
} from 'antd';
import './ClientUserProfile.scss';
import Title from 'antd/lib/typography/Title';
import { Link, useLocation } from 'react-router-dom';

import ClientUserProfile from './ClientUserProfile';
import ClientUserProfileAccountInfo from './ClientUserProfileAccountInfo';
import uploadIcon from '../../../assets/images/upload-icon.png';
import * as ROUTES from '../../../Routes/Routes';
import CSVManagement from '../../CSVManagement/CSVManagement';

const ClientUserProfileWrapper = () => {
  const [userView, setUserView] = useState<boolean>(true);
  const location = useLocation();
  const logoutUser = () => {
    localStorage.removeItem('user');
    console.log('user logged out');
  };

  const items: TabsProps['items'] = [
    {
      label: 'User Profile',
      key: 'user-profile',
      children: <ClientUserProfile />,
    },
    {
      label: 'Data Management',
      key: 'data-management',
      children: <CSVManagement />,
    },
  ];

  return (
    <>
      <Row gutter={16} style={{ display: 'flex', flexWrap: 'wrap' }}>
        <Col span={4}>
          <Breadcrumb>
            <Breadcrumb.Item>
              <Link to={ROUTES.DASHBOARD_NCR}>Home</Link>
            </Breadcrumb.Item>
            <Breadcrumb.Item>My Account</Breadcrumb.Item>
          </Breadcrumb>
        </Col>
      </Row>
      <Row>
        <Col span={24} className="client-header" id="clientNav">
          <h1 className="page-title">My Account</h1>
        </Col>
      </Row>
      <Row>
        <Col span={24}>
          <Tabs defaultActiveKey="1" tabPosition="left" items={items} />
        </Col>
      </Row>
    </>
  );
};

export default ClientUserProfileWrapper;
