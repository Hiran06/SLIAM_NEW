/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { Card, Tabs, TabsProps, Upload } from 'antd';

import CSVUploads from './CSVUploads/CSVUploads';

const { Dragger } = Upload;

const CSVManagement = () => {
  const items: TabsProps['items'] = [
    {
      label: 'Uploads History',
      key: 'upload-history',
      children: <CSVUploads />,
    },
  ];

  return (
    <Card title="Data Management">
      <Tabs
        defaultActiveKey="sliam"
        size="small"
        style={{ marginBottom: 32 }}
        items={items}
        type="line"
      />
    </Card>
  );
};

export default CSVManagement;
