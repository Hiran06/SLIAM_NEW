/* eslint-disable react/jsx-props-no-spreading */
import React, { useState } from 'react';

import { InboxOutlined } from '@ant-design/icons';
import { UploadProps, message, Select, Collapse } from 'antd';
import Dragger from 'antd/lib/upload/Dragger';

import useAxiosPrivate from '../../../hooks/useAxiosPrivate';

interface Props {
  sliam?: boolean;
}

const CSVUploader: React.FC<Props> = ({ sliam }) => {
  const [uploadFileType, setUploadFileType] = React.useState('Select Field');
  const axiosPrivate = useAxiosPrivate();

  // const [dropdownDataItems, setDropdownDataItems] = useState([
  //   { id: 'customers', value: 'Customers' },
  //   { id: 'sites', value: 'Sites' },
  //   { id: 'assets', value: 'Assets' },
  //   { id: 'contracts', value: 'Contracts' },
  // ]);

  //  const [dropdownItems, setDropdownDataItems] = useState([
  //    { id: 'customers', value: 'Customers' },
  //    { id: 'sites', value: 'Sites' },
  //    { id: 'assets', value: 'Assets' },
  //    { id: 'contracts', value: 'Contracts' },
  //  ]);

  const props: UploadProps = {
    name: 'file',
    multiple: false,
    accept: '.csv, .xlsx',
    // action: `${process.env.REACT_APP_API_URL}impex/import/${uploadFileType}`,
    customRequest: (options: any) => {
      const formData = new FormData();
      formData.append('file', options.file);
      axiosPrivate({
        method: 'POST',
        url: `${process.env.REACT_APP_API_URL}impex/import/${uploadFileType}`,
        data: formData,
      })
        .then((res) => {
          options.onSuccess(res, options.file);
        })
        .catch((err) => {
          options.onError(err, options.file);
        });
    },
    onChange(info) {
      const { status } = info.file;
      if (status !== 'uploading') {
        console.log(info.file, info.fileList);
      }
      if (status === 'done') {
        message.success(`${info.file.name} file uploaded successfully.`);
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
        defaultValue="assets"
        value={uploadFileType}
        onChange={(e) => setUploadFileType(e)}
        style={{ width: 120 }}
      >
        {sliam ? (
          <>
            <Select.Option value="geotag-import">Geo Data</Select.Option>
            <Select.Option value="Geo">Sliam Data</Select.Option>
          </>
        ) : (
          <>
            <Select.Option value="customers">Customers</Select.Option>
            <Select.Option value="sites">Sites</Select.Option>
            <Select.Option value="assets">Assets</Select.Option>
            <Select.Option value="contracts">Contracts</Select.Option>
          </>
        )}
      </Select>
      <br />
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

      <Dragger
        {...props}
        height={200}
        disabled={uploadFileType === 'Select Field'}
      >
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
