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
} from 'antd';
import './NCRUserProfile.scss';
import Title from 'antd/lib/typography/Title';
import { Link } from 'react-router-dom';

import NCRUserProfile from './NCRUserProfile';
import NCRUserProfileAccountInfo from './NCRUserProfileAccountInfo';
import uploadIcon from '../../../assets/images/upload-icon.png';
import * as ROUTES from '../../../Routes/Routes';

const NCRUserProfileWrapper = () => {
  const [userView, setUserView] = useState<boolean>(true);
  return (
    <Row gutter={16} className="h-full">
      <Col span={4}>
        <Breadcrumb>
          <Breadcrumb.Item>
            <Link to={ROUTES.DASHBOARD_NCR}>Home</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>User Profile</Breadcrumb.Item>
        </Breadcrumb>
        <h1 className="my-profile-header">My Profile</h1>
        <Menu
          style={{
            width: 256,
          }}
          mode="inline"
        >
          <Menu.Item key="myinfo" onClick={() => setUserView(true)}>
            User Info
          </Menu.Item>
          <Menu.Item key="acctinfo" onClick={() => setUserView(false)}>
            Account Info
          </Menu.Item>
          <Menu.Item key="logout">
            <Link to="/">Logout</Link>
          </Menu.Item>
        </Menu>
      </Col>
      <Col span={20}>
        <div>
          {userView ? <NCRUserProfile /> : <NCRUserProfileAccountInfo />}
        </div>
      </Col>
    </Row>
  );
};

export default NCRUserProfileWrapper;
