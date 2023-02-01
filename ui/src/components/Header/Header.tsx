import React from 'react';

import './Header.scss';

import { Layout, Menu, MenuProps } from 'antd';
import { useLocation, Link } from 'react-router-dom';

import NCR from '../../assets/images/NCR_logo_without_background.png';
import * as ROUTES from '../../Routes/Routes';

const { SubMenu } = Menu;
const MenuItemGroup = Menu.ItemGroup;

const items: MenuProps['items'] = [
  {
    label: (
      <a href="https://ant.design" target="_blank" rel="noopener noreferrer">
        Navigation Four - Link
      </a>
    ),
    key: 'alipay',
  },
];

const MainHeader = () => {
  const location = useLocation();

  return (
    <div className="top-banner shadow">
      <div className="py-2 px-8 sm:px-6 lg:px-8 logo-container">
        <img
          className="h-6 w-20 mr-6 mt-0.5"
          src={NCR}
          alt="NCR-Logo-Transparent"
        />

        <p className="text-xl font-bold tracking-tight text-gray-900 logo-text">
          Shared Ledger
        </p>
      </div>
    </div>
  );
};
export default MainHeader;
