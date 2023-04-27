import React, { useState } from 'react';

import { BellOutlined, UserOutlined } from '@ant-design/icons';
import { useKeycloak } from '@react-keycloak/web';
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
import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import useLogout from '../../../hooks/useLogout';
import * as ROUTES from '../../../Routes/Routes';
import Footer from '../../Footer/Footer';
import MainHeader from '../../Header/Header';
import './DashboardNCR.scss';
import NotFoundPage from '../../NotFoundPage/NotFoundPage';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;
const { Header, Content } = Layout;

const DashboardNCR: React.FC = () => {
  const location = useLocation();
  const logout = useLogout();
  const [current, setCurrent] = useState('home');

  const handleLogout = async () => {
    await logout();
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
        <Button type="link" size="small" onClick={() => handleLogout()}>
          Logout
        </Button>
      ),
    },
  ];

  const mainMenuItems: MenuProps['items'] = [
    {
      key: 'ncr',
      title: 'Home',
      label: (
        <Link
          className={
            location.pathname === `${ROUTES.DASHBOARD_NCR}` ? 'active' : ''
          }
          to={ROUTES.DASHBOARD_NCR}
        >
          Home
        </Link>
      ),
    },
    {
      key: '2',
      title: 'Assets',
      label: (
        <Link
          className={location.pathname === `${ROUTES.ASSETS}` ? 'active' : ''}
          to={ROUTES.ASSETS}
        >
          Assets
        </Link>
      ),
    },
    {
      key: '3',
      title: 'Contracts',
      label: (
        <Link
          className={
            location.pathname === `${ROUTES.CONTRACTS}` ? 'active' : ''
          }
          to={ROUTES.CONTRACTS}
        >
          Contracts
        </Link>
      ),
    },
    {
      key: '4',
      title: 'Customers',
      label: (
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
      ),
    },
    {
      key: 'Data Management',
      title: 'Data Management',
      label: (
        <Link
          className={
            location.pathname.includes(`${ROUTES.DATA_MANAGEMENT}`) === true
              ? 'active'
              : ''
          }
          to={ROUTES.DATA_MANAGEMENT}
        >
          Data Management
        </Link>
      ),
    },
    {
      key: '6',
      title: 'My Account',
      style: { marginLeft: 'auto' },
      label: (
        <Dropdown menu={{ items }} placement="bottomRight">
          <Avatar className="UserAvatar" icon={<UserOutlined />} />
        </Dropdown>
      ),
    },
  ];

  return (
    <div className="site-layout">
      <PersistLogin>
        <RequireAuth allowedRoles={[UserRole.admin]}>
          <Header>
            <Row>
              <Col span={24}>
                <MainHeader />
                <Menu
                  mode="horizontal"
                  theme="light"
                  className="main-nav"
                  items={mainMenuItems}
                  selectedKeys={
                    current.includes(location.pathname) ? [current] : []
                  }
                />
              </Col>
            </Row>
          </Header>
          <section className="content">
            <Outlet />
          </section>
          <Footer />
        </RequireAuth>
      </PersistLogin>
    </div>
  );
};

export default DashboardNCR;
