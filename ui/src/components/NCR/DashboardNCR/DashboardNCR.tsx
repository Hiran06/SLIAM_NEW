import React, { useState } from 'react';

import { BellOutlined, UserOutlined } from '@ant-design/icons';
import {
  Layout,
  Menu,
  Row,
  Col,
  Avatar,
  Dropdown,
  MenuProps,
  Button,
} from 'antd';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';

import AuthServices from '../../../APIServices/AuthServices';
import * as ROUTES from '../../../Routes/Routes';
import Footer from '../../Footer/Footer';
import MainHeader from '../../Header/Header';
import './DashboardNCR.scss';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;
const { Header, Content } = Layout;

const DashboardNCR: React.FC = () => {
  const location = useLocation();
  const navigate = useNavigate();

  const logout = async () => {
    try {
      const response = await AuthServices.logoutUser();
      sessionStorage.removeItem('token');
      navigate('/');
      return response;
    } catch (error) {
      console.log(error);
    }
  };

  const items: MenuProps['items'] = [
    {
      key: '1',
      label: (
        <Link
          className={
            location.pathname === `${ROUTES.USER_PROFILE}` ? 'active' : ''
          }
          to={ROUTES.USER_PROFILE}
        >
          My Account
        </Link>
      ),
    },
    {
      key: '2',
      label: (
        <Button type="link" size="small" onClick={() => logout()}>
          Logout
        </Button>
      ),
    },
  ];

  return (
    <div className="site-layout">
      <Header>
        <Row>
          <Col span={24}>
            <MainHeader />
            <Menu mode="horizontal" theme="light" className="main-nav">
              <Menu.Item key="home">
                <Link
                  className={
                    location.pathname === `${ROUTES.DASHBOARD_NCR}`
                      ? 'active'
                      : ''
                  }
                  to={ROUTES.DASHBOARD_NCR}
                >
                  Home
                </Link>
              </Menu.Item>
              <Menu.Item key="assets">
                <Link
                  className={
                    location.pathname === `${ROUTES.ASSETS}` ? 'active' : ''
                  }
                  to={ROUTES.ASSETS}
                >
                  Assets
                </Link>
              </Menu.Item>
              <Menu.Item key="contracts">
                <Link
                  className={
                    location.pathname === `${ROUTES.CONTRACTS}` ? 'active' : ''
                  }
                  to={ROUTES.CONTRACTS}
                >
                  Contracts
                </Link>
              </Menu.Item>
              <Menu.Item key="Customers">
                <Link
                  className={
                    location.pathname.includes(`${ROUTES.CUSTOMERS}`) === true
                      ? 'active'
                      : ''
                  }
                  to={ROUTES.CUSTOMERS}
                >
                  Customers
                </Link>
              </Menu.Item>
              <Menu.Item style={{ marginLeft: 'auto' }}>
                <Dropdown menu={{ items }} placement="bottomRight">
                  <Avatar className="UserAvatar" icon={<UserOutlined />} />
                </Dropdown>
              </Menu.Item>
            </Menu>
          </Col>
        </Row>
      </Header>
      <section className="content">
        <Outlet />
      </section>
      <Footer />
    </div>
  );
};

export default DashboardNCR;
