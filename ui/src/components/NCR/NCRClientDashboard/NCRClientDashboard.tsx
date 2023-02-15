import React, { useState } from 'react';

import {
  AppstoreOutlined,
  MailOutlined,
  SettingOutlined,
} from '@ant-design/icons';
import type { TabsProps } from 'antd';
import { Tabs, Breadcrumb, Row, Col, Card } from 'antd';

import './NCRClientDashboard.scss';
import ClientAssets from '../../NCRClient/ClientAssets/ClientAssets';
import ClientContracts from '../../NCRClient/ClientContracts/ClientContracts';
import ClientInfo from '../../NCRClient/ClientInfo/ClientInfo';
import ClientServices from '../../NCRClient/ClientServices/ClientServices';
import NCRClientHome from '../../NCRClient/NCRClientHome/NCRClientHome';

const items: TabsProps['items'] = [
  {
    label: 'Client Home',
    key: 'client-home',
    children: <NCRClientHome />,
  },
  {
    label: 'Assets',
    key: 'assets',
    children: <ClientAssets />,
  },
  {
    label: 'Contracts',
    key: 'contracts',
    children: <ClientContracts />,
  },
  // {
  //   label: 'Services',
  //   key: 'services',
  //   children: <ClientServices />,
  // },
  // {
  //   label: 'Client Information',
  //   key: 'client-information',
  //   children: <ClientInfo />,
  // },
];

const NCRClientDashboard: React.FC = () => {
  const [current, setCurrent] = useState('mail');

  const onChange = (e: any) => {
    console.log('click ', e);
    setCurrent(e.key);
  };

  return (
    <div className="client-dashboard">
      <Row gutter={20} className="breadcrumb">
        <Col span={24}>
          <Breadcrumb>
            <Breadcrumb.Item>Home</Breadcrumb.Item>
            <Breadcrumb.Item>Customer Account</Breadcrumb.Item>
          </Breadcrumb>
        </Col>
      </Row>

      <Row gutter={20} className="h-full">
        <Col span={24}>
          <h1 className="page-title">Customer Account Name</h1>
          <Tabs
            defaultActiveKey="1"
            className="light-tabs"
            items={items}
            onChange={(e) => onChange}
          />
        </Col>
      </Row>
    </div>
  );
};

export default NCRClientDashboard;
