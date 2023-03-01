import React from 'react';

import { Card, Table } from 'antd';

const currentServices = [
  {
    key: '1',
    serviceno: '6622-2000-6000',
    servicetype: 'Break Fix',
    start: '2021-12-01',
    end: '2023-12-01',
  },
  {
    key: '2',
    serviceno: '1234-5678-9101',
    servicetype: 'Software Update',
    start: '2022-01-01',
    end: '2024-01-01',
  },
  {
    key: '3',
    serviceno: '9876-5432-1111',
    servicetype: 'Service A',
    start: '2022-01-01',
    end: '2024-01-01',
  },
  {
    key: '4',
    serviceno: '9625-5432-5678',
    servicetype: 'Service B',
    start: '2022-04-01',
    end: '2023-04-01',
  },
  {
    key: '5',
    serviceno: '9612-3456-7890',
    servicetype: 'Service C',
    start: '2022-05-01',
    end: '2024-05-01',
  },
];
const pastServices = [
  {
    key: '1',
    serviceno: '6622-2000-6000',
    servicetype: 'Break Fix',
    start: '2021-12-01',
    end: '2022-12-01',
  },
  {
    key: '2',
    serviceno: '1029-3847-5665',
    servicetype: 'Service D',
    start: '2022-01-01',
    end: '2023-01-01',
  },
  {
    key: '3',
    serviceno: '5647-3829-1001',
    servicetype: 'Service E',
    start: '2020-01-01',
    end: '2021-01-01',
  },
];

const columns = [
  {
    title: 'Service Number',
    dataIndex: 'serviceno',
    key: 'serviceno',
  },
  {
    title: 'Service Type',
    dataIndex: 'servicetype',
    key: 'servicetype',
  },
  {
    title: 'Start Date',
    dataIndex: 'start',
    key: 'start',
  },
  {
    title: 'End Date',
    dataIndex: 'end',
    key: 'end',
  },
];

const AssetServices = () => {
  return (
    <Card title="Asset Services">
      <h3 style={{ fontSize: 'large', color: '#5a5a5a' }}>Current Services</h3>
      <Table
        dataSource={currentServices}
        columns={columns}
        pagination={false}
      />
      <br />
      <h4 style={{ fontSize: 'large', color: '#5a5a5a' }}>Past Services</h4>
      <Table dataSource={pastServices} columns={columns} pagination={false} />
    </Card>
  );
};

export default AssetServices;
