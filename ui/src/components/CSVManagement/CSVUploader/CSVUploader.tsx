/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { InboxOutlined } from '@ant-design/icons';
import { UploadProps, message, Select } from 'antd';
import Dragger from 'antd/lib/upload/Dragger';

import CSVServices from '../../../APIServices/CSVServices';

const CSVUploader = () => {
  const [uploadFileType, setUploadFileType] = React.useState('assets');
  const props: UploadProps = {
    name: 'file',
    multiple: false,
    accept: '.csv',
    action: `http://localhost:8080/impex/import/${uploadFileType}`,
    onChange(info) {
      const { status } = info.file;
      if (status !== 'uploading') {
        console.log(info.file, info.fileList);
      }
      if (status === 'done') {
        message.success(`${info.file.name} file uploaded successfully.`);
        CSVServices.uploadCSV(uploadFileType, info.file.originFileObj).then(
          (res) => {
            console.log(res, 'response');
            console.log(uploadFileType, 'file type');
          }
        );
      } else if (status === 'error') {
        message.error(`${info.file.name} file upload failed.`);
      }
    },
    onDrop(e) {
      console.log('Dropped files', e.dataTransfer.files);
    },
  };

  return (
    <>
      <Select
        defaultValue="Assets"
        value={uploadFileType}
        onChange={(e) => setUploadFileType(e)}
        style={{ width: 120 }}
      >
        <Select.Option value="assets">Assets</Select.Option>
        <Select.Option value="contracts">Contracts</Select.Option>
        <Select.Option value="customers">Customers</Select.Option>
        <Select.Option value="sites">Sites</Select.Option>
        <Select.Option value="services">Services</Select.Option>
      </Select>
      <br />
      <h3
        style={{
          textAlign: 'center',
          marginTop: '1rem',
          textTransform: 'capitalize',
        }}
      >
        Upload {uploadFileType} data
      </h3>

      <Dragger {...props} height={200}>
        <p className="ant-upload-drag-icon">
          <InboxOutlined />
        </p>
        <p className="ant-upload-text">
          Click or drag file to this area to upload {uploadFileType}
        </p>
        <p className="ant-upload-hint">
          Support for a single or bulk upload. Strictly prohibit from uploading
          company data or other band files
        </p>
      </Dragger>
    </>
  );
};

export default CSVUploader;
