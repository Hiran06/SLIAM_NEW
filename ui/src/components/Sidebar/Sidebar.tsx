import React, { useCallback, useContext, useMemo, useState } from 'react';

import {
  HomeOutlined,
  DatabaseOutlined,
  ControlOutlined,
  FileProtectOutlined,
  TeamOutlined,
  EnvironmentOutlined,
  SettingOutlined,
  UnorderedListOutlined,
  LogoutOutlined,
  QuestionCircleFilled,
  RocketOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
} from '@ant-design/icons';
import { Popover, Tooltip } from 'antd';
import { useLocation, useNavigate } from 'react-router-dom';

import { TourContext } from '../../Context/TourContext';

import './Sidebar.scss';
import NCRLogoSmall from '../../assets/images/ncr-white-logo.svg';
import NCRLogo from '../../assets/images/ncr-white-logo-with-text.svg';
import useAuth from '../../hooks/useAuth';
import useLogout from '../../hooks/useLogout';
import * as ROUTES from '../../Routes/Routes';
import { RequiredHelp } from '../comman/RequiredHelp';
import Footer from '../Footer/Footer';
import { getLatestRelease } from '../../utils/releaseNotes';
import { getUserRole } from '../../utils/userRole';

interface NavItem {
  key: string;
  icon: React.ReactNode;
  label: string;
  path: string;
}

const Sidebar: React.FC = () => {
  const user = JSON.parse(localStorage.getItem('user') as string);
  const [collapsed, setCollapsed] = useState(
    JSON.parse(localStorage.getItem('collapsed') || 'false')
  );
  localStorage.setItem('collapsed', JSON.stringify(collapsed));
  const { auth } = useAuth();
  const logout = useLogout();
  const location = useLocation();
  const navigate = useNavigate();
  const tourContext = useContext(TourContext);

  const setNavItemRef = useCallback(
    (key: string, el: HTMLElement | null) => {
      if (tourContext) {
        tourContext.navItemRefs.current[key] = el;
      }
    },
    [tourContext]
  );

  const handleLogout = () => {
    logout();
  };

  const isActive = (item: NavItem): boolean => {
    const path = location.pathname;
    if (item.key === 'home')
      return (
        path === ROUTES.DASHBOARD_NCR ||
        path === ROUTES.DASHBOARD_NCR_CLIENT ||
        path === '/'
      );
    if (item.key === 'control-panel')
      return (
        path.includes(`/${ROUTES.CONTROL_PANEL_SERVICETAG}`) ||
        path.includes(`/${ROUTES.CONTROL_PANEL_SITENAME}`) ||
        path.includes(`/${ROUTES.CONTROL_PANEL_MAC_REQUEST}`)
      );
    if (item.key === 'asset-list') return true;
    return path.split('/')[2] === item.path;
  };

  const ncrAdminGroups: NavItem[] = [
    {
      key: 'customers',
      icon: <TeamOutlined />,
      label: 'Customers',
      path: ROUTES.CUSTOMERS,
    },
    /* {
      key: 'home',
      icon: <HomeOutlined />,
      label: 'Home',
      path: ROUTES.DASHBOARD_NCR,
    }, */
    {
      key: 'assets',
      icon: <DatabaseOutlined />,
      label: 'Assets',
      path: ROUTES.ASSETS,
    },
    {
      key: 'contracts',
      icon: <FileProtectOutlined />,
      label: 'Contracts',
      path: ROUTES.CONTRACTS,
    },
    {
      key: 'control-panel',
      icon: <ControlOutlined />,
      label: 'Control Panel',
      path: ROUTES.CONTROL_PANEL_SERVICETAG,
    },
    {
      key: 'customer-map',
      icon: <EnvironmentOutlined />,
      label: 'Customer Map',
      path: ROUTES.CUSTOMER_MAP,
    },
    {
      key: 'data-management',
      icon: <SettingOutlined />,
      label: 'Data Management',
      path: ROUTES.DATA_MANAGEMENT,
    },
  ];

  const ncrClientGroups: NavItem[] = [
    {
      key: 'asset-list',
      icon: <DatabaseOutlined />,
      label: 'Asset List',
      path: ROUTES.ASSET_LIST,
    },
  ];

  const ncrUserGroups: NavItem[] = [
    {
      key: 'customers',
      icon: <TeamOutlined />,
      label: 'Customers',
      path: ROUTES.CUSTOMERS,
    },
    {
      key: 'assets',
      icon: <DatabaseOutlined />,
      label: 'Assets',
      path: ROUTES.ASSETS,
    },
  ];

  const getNavItems = (): NavItem[] => {
    if (auth?.roles?.includes('ncr-admin')) return ncrAdminGroups;
    if (auth?.roles?.includes('ncr-client')) return ncrClientGroups;
    if (auth?.roles?.includes('ncr-user')) return ncrUserGroups;
    return [];
  };

  const renderNavItem = (item: NavItem) => {
    const active = isActive(item);
    const button = (
      <button
        key={item.key}
        ref={(el) => setNavItemRef(item.key, el)}
        type="button"
        onClick={() => navigate(item.path)}
        className={`sidebar-nav-item ${active ? 'active' : ''}`}
      >
        <span className="sidebar-nav-icon">{item.icon}</span>
        {!collapsed && <span className="sidebar-nav-label">{item.label}</span>}
      </button>
    );

    if (collapsed) {
      return (
        <Tooltip key={item.key} title={item.label} placement="right">
          {button}
        </Tooltip>
      );
    }

    return button;
  };

  const role = useMemo(() => getUserRole(auth), [auth]);
  const latestRelease = useMemo(
    () => (role ? getLatestRelease(role, new Date()) : null),
    [role]
  );

  return (
    <aside className={`sidebar ${collapsed ? 'collapsed' : 'expanded'}`}>
      {/* Header */}
      <div className="sidebar-header">
        {!collapsed && (
          <div className="flex flex-col gap-1 sidebar-logo pl-3.5">
            <img src={NCRLogo} alt="NCR Logo" className="logo-expanded" />
            <span className="text-white text-xs pl-7 self-start">IAM</span>
          </div>
        )}
        <button
          type="button"
          className="sidebar-toggle ml-1"
          onClick={() => setCollapsed(!collapsed)}
        >
          {collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
        </button>
      </div>
      {/* <span className="text-sm tracking-tight text-white my-2 pl-7">
        Greetings, {user?.name.split(',')[1].trim()}
      </span> */}
      <div className="sidebar-separator mt-0.5 mb-7" />
      {/* Navigation */}
      <nav className="sidebar-nav">
        {getNavItems().map((item) => renderNavItem(item))}
      </nav>
      {/* Footer */}
      <div className="sidebar-footer">
        <div className="sidebar-footer-actions mb-5">
          <Popover
            content={<RequiredHelp page="dashboard" />}
            placement="right"
          >
            <Tooltip title={collapsed ? 'Help' : ''} placement="right">
              <button type="button" className="sidebar-footer-btn">
                <QuestionCircleFilled />
                {!collapsed && <span>Help</span>}
              </button>
            </Tooltip>
          </Popover>
          <Tooltip title={collapsed ? 'Log out' : ''} placement="right">
            <button
              type="button"
              className="sidebar-footer-btn"
              onClick={handleLogout}
            >
              <LogoutOutlined />
              {!collapsed && <span>Log out</span>}
            </button>
          </Tooltip>
          {latestRelease && (
            <Tooltip
              title={collapsed && `v${latestRelease.version}`}
              placement="right"
            >
              <button
                type="button"
                className="sidebar-footer-btn self-center text-xs"
                onClick={() => tourContext?.startTour()}
              >
                <RocketOutlined />
                {!collapsed && <span>v{latestRelease.version}</span>}
              </button>
            </Tooltip>
          )}
        </div>
      </div>
      <div className="sidebar-separator mt-0.5 mb-1" />
      {!collapsed && <Footer />}
    </aside>
  );
};

export default Sidebar;
