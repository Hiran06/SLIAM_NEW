import React, { useState, useEffect } from 'react';

import './Header.scss';
import { LogoutOutlined, QuestionCircleFilled } from '@ant-design/icons';
import { Button, Popover } from 'antd';
import { Link } from 'react-router-dom';

import NCR from '../../assets/images/ncr_atleos_lg_rgb_pos.png';
import { CustomerRole } from '../../auth/AuthProvider';
import useAuth from '../../hooks/useAuth';
import useLogout from '../../hooks/useLogout';
import * as ROUTES from '../../Routes/Routes';
import { RequiredHelp } from '../comman/RequiredHelp';

const MainHeader = () => {
  const { location } = window;
  const { auth } = useAuth();
  const logout = useLogout();
  const [admin, setAdmin] = useState(false);
  const [preferredUsername, setPreferredUsername] = useState<string | null>(
    null
  );

  const handleLogout = async () => {
    await logout();
  };

  useEffect(() => {
    setPreferredUsername(auth.username);
    // if (auth.roles?.includes('ncr-admin')) {
    setAdmin(true);
    // }
  }, [auth]);

  const userLinks = [
    /* {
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
    }, */
    {
      key: '2',
      label: (
        <Popover
          content={<RequiredHelp page="dashboard" />}
          placement="bottomLeft"
        >
          <Button
            icon={<QuestionCircleFilled className="text-ncr-brand-dark-teal" />}
            type="default"
            style={{ insetInlineEnd: 24 }}
            shape="circle"
          />
        </Popover>
      ),
    },
    {
      key: '3',
      label: (
        <Button type="link" size="small" onClick={() => handleLogout()}>
          <LogoutOutlined />
        </Button>
      ),
    },
  ];

  const mainMenuItems =
    preferredUsername &&
    Object.values(CustomerRole).includes(preferredUsername as CustomerRole)
      ? [
          {
            key: '2',
            title: 'Asset List',
            label: (
              <Link
                className={
                  location.pathname ===
                  `${ROUTES.DASHBOARD_NCR}/${ROUTES.ASSET_LIST}`
                    ? 'active'
                    : ''
                }
                to={ROUTES.ASSET_LIST}
              >
                Asset List
              </Link>
            ),
          },
        ]
      : [
          {
            key: '1',
            title: 'Home',
            label: (
              <Link
                className={
                  location.pathname === ROUTES.DASHBOARD_NCR ? 'active' : ''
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
                className={
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.ASSETS}`
                  )
                    ? 'active'
                    : ''
                }
                to={ROUTES.ASSETS}
              >
                Assets
              </Link>
            ),
          },
          {
            key: '3',
            title: 'Control Panel',
            label: (
              <Link
                className={
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.CONTROL_PANEL_SERVICETAG}`
                  ) ||
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.CONTROL_PANEL_SITENAME}`
                  )
                    ? 'active'
                    : ''
                }
                to={ROUTES.CONTROL_PANEL_SERVICETAG}
              >
                Control Panel
              </Link>
            ),
          },
          {
            key: '4',
            title: 'Contracts',
            label: (
              <Link
                className={
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.CONTRACTS}`
                  )
                    ? 'active'
                    : ''
                }
                to={ROUTES.CONTRACTS}
              >
                Contracts
              </Link>
            ),
          },

          {
            key: '5',
            title: 'Customers',
            label: (
              <Link
                className={
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.CUSTOMERS}`
                  )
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
            key: '6',
            title: 'Customer Map',
            label: (
              <Link
                className={
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.CUSTOMER_MAP}`
                  )
                    ? 'active'
                    : ''
                }
                to={ROUTES.CUSTOMER_MAP}
              >
                Customer Map
              </Link>
            ),
          },
          {
            key: '7',
            title: 'Data Management',
            label: (
              <Link
                className={
                  location.pathname.includes(
                    `${ROUTES.DASHBOARD_NCR}/${ROUTES.DATA_MANAGEMENT}`
                  )
                    ? 'active'
                    : ''
                }
                to={ROUTES.DATA_MANAGEMENT}
              >
                Data Management
              </Link>
            ),
          },
          // {
          //   key: '5',
          //   title: 'My Account',
          //   style: { marginLeft: 'auto' },
          //   label: (
          //     <Dropdown menu={{ items }} placement="bottomRight">
          //       <Avatar className="UserAvatar" icon={<UserOutlined />} />
          //     </Dropdown>
          //   ),
          // },
        ];

  return (
    <div className="top-banner shadow shadow-ncr-brand-light-teal text-ncr-brand-dark-teal flex items-center justify-between px-6 py-2 mb-6 tracking-tight">
      <div className="logo-container">
        <img
          className="h-10 w-auto mr-6 mt-0.5"
          src={NCR}
          alt="NCR-Logo-Transparent"
        />
      </div>
      {admin && (
        <div className="flex items-center justify-between w-full self-center main-nav">
          <div className="flex items-center justify-start gap-10 app-nav">
            {mainMenuItems.map((item) => (
              <div key={item.key}>{item.label}</div>
            ))}
          </div>
          <div className="flex items-center justify-end user-nav">
            {userLinks.map((item) => (
              <div key={item.key} className="self-end">
                {item.label}
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
export default MainHeader;
