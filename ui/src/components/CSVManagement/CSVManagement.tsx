/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { Card, Tabs, TabsProps, Upload } from 'antd';

import CSVUploader from './CSVUploader/CSVUploader';
import CSVUploads from './CSVUploads/CSVUploads';

const { Dragger } = Upload;

const CSVManagement = () => {
  const items: TabsProps['items'] = [
    {
      label: 'Uploader',
      key: 'uploader',
      children: <CSVUploader />,
    },
    {
      label: 'Uploads History',
      key: 'upload-history',
      children: <CSVUploads />,
    },
  ];

  return (
    <Card title="CSV Management">
      <Tabs
        defaultActiveKey="1"
        size="small"
        style={{ marginBottom: 32 }}
        items={items}
        type="line"
      />
    </Card>
  );
};

export default CSVManagement;
