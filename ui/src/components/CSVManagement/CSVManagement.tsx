/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { InboxOutlined } from '@ant-design/icons';
import {
  Card,
  Divider,
  Select,
  Tabs,
  TabsProps,
  Upload,
  UploadProps,
  message,
} from 'antd';

import CSVDownloads from './CSVDownloads/CSVDownloads';
import CSVUploads from './CSVUploads/CSVUploads';
import CSVSevices from '../../APIServices/CSVServices';
import NCRUserProfile from '../NCR/NCRUserProfile/NCRUserProfile';

const { Dragger } = Upload;

const CSVManagement = () => {
  const [uploadFileType, setUploadFileType] = React.useState('asset');

  const items: TabsProps['items'] = [
    {
      label: 'Uploads',
      key: 'uploads',
      children: <CSVUploads />,
    },
    {
      label: 'Downloads',
      key: 'downloads',
      children: <CSVDownloads />,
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
