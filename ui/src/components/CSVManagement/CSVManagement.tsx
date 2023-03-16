/* eslint-disable react/jsx-props-no-spreading */
import React, { useEffect } from 'react';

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

import CSVUploader from './CSVUploader/CSVUploader';
import CSVUploads from './CSVUploads/CSVUploads';
import CSVSevices from '../../APIServices/CSVServices';
import CSVServices from '../../APIServices/CSVServices';
import NCRUserProfile from '../NCR/NCRUserProfile/NCRUserProfile';

const { Dragger } = Upload;

const CSVManagement = () => {
  const [uploadFileType, setUploadFileType] = React.useState('asset');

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

  useEffect(() => {
    CSVServices.getUploadList().then((res) => {
      console.log(res, 'response');
    });
  }, []);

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
