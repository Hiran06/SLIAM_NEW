/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { Card, Tabs, TabsProps, Upload } from 'antd';

import CSVManagement from '../CSVManagement/CSVManagement';
import CSVUploader from '../CSVManagement/CSVUploader/CSVUploader';
import CSVUploads from '../CSVManagement/CSVUploads/CSVUploads';

const { Dragger } = Upload;

const DataManagement = () => {
  const items: TabsProps['items'] = [
    {
      label: 'Uploader',
      key: 'uploader',
      children: <CSVUploader />,
    },
    {
      label: 'Data',
      key: 'upload-history',
      children: <CSVManagement />,
    },
  ];

  return (
    <Card title="Data Management">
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

export default DataManagement;
