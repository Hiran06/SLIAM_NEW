import React from 'react';

import { Card, Tabs } from 'antd';
import type { TabsProps } from 'antd';
import { useLocation, useNavigate } from 'react-router-dom';

import TabServiceTag from './TabServiceTag';
import TabSiteName from './TabSiteName';

const items: TabsProps['items'] = [
  {
    key: 'service-tag',
    label: 'Service Tag',
    children: <TabServiceTag />,
  },
  /* {
    key: 'site-name',
    label: 'Site Name',
    children: <TabSiteName />,
  }, */
];

const NCRControlPanel = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const currentTab = location.pathname.split('/').pop() || 'service-tag';
  const handleTabChange = (key: string) => {
    navigate(`/ncr/control-panel/${key}`);
  };
  return (
    <Card title="Control Panel">
      <Tabs
        defaultActiveKey={currentTab}
        items={items}
        onTabClick={(key) => handleTabChange(key)}
        size="small"
        type="line"
        indicator={{ size: (origin) => origin - 20, align: 'center' }}
      />
    </Card>
  );
};

export default NCRControlPanel;
