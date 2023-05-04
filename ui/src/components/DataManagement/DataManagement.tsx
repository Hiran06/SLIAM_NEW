/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { Card, Tabs, TabsProps, Upload } from 'antd';

import CSVManagement from '../CSVManagement/CSVManagement';
import CSVUploader from '../CSVManagement/CSVUploader/CSVUploader';
import CSVUploads from '../CSVManagement/CSVUploads/CSVUploads';
import Downloader from '../CSVManagement/Downloader/Downloader';

const { Dragger } = Upload;

const DataManagement = () => {
  const items: TabsProps['items'] = [
    {
      label: 'SliAM Uploader',
      key: 'sliamUploader',
      children: <CSVUploader sliam />,
    },
    {
      label: 'Downloader',
      key: 'downloader',
      children: <Downloader />,
    },
    {
      label: 'Dataset Uploader',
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
