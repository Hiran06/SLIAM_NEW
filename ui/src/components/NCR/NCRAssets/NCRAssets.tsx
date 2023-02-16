/* eslint-disable react/jsx-props-no-spreading */
import React, { useState } from 'react';

import { InboxOutlined } from '@ant-design/icons';
import type { UploadProps } from 'antd';
import {
  Row,
  Col,
  Button,
  Drawer,
  Select,
  Form,
  Input,
  Radio,
  Alert,
  Divider,
  Upload,
  message,
  notification,
  Space,
} from 'antd';

import { AssetType } from '../../../models/AssetType';
import AssetsService from '../../../services/AssetsService';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import './NCRAssets.scss';

const { Dragger } = Upload;

const props: UploadProps = {
  name: 'file',
  multiple: false,
  accept: '.csv',
  action: 'https://www.mocky.io/v2/5cc8019d300000980a055e76',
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

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const NCRAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loading, setLoading] = useState(false);
  const [newAsset, setNewAsset] = useState<AssetType>();

  const [api, contextHolder] = notification.useNotification();

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

  const onCreateAsset = async () => {
    setLoading(true);
    try {
      const response = await AssetsService.createNewAsset({
        id: 'd89262f2-4f41-4f44-b118-c183b9052b28',
        assetType: 'ATM',
        itemInstance: '3388-36326-36d1323',
        manufacturer: 'NCR Corporationd',
        productId: '3675-3253-3562d12323',
        serialNbr: '98235-35-1245122323',
        softwareKeyId: 'dfjkghjt34df22323',
        owner: 'NCR Corporation',
        address: {
          addressLine1: '',
          addressLine2: '',
          city: '',
          state: '',
          province: '',
          postalCode: '',
          country: '',
        },
        geotag: '',
        retired: false,
        contract: '12121223',
        status: 'US',
        createdBy: 'unknown',
        updatedBy: 'unknown',
        createdAt: '2023-02-16T13:10:28.455',
        updatedAt: '2023-02-16T13:10:28.456',
        active: true,
      });
      console.log(response);
      setSuccessfulAssetCreation(true);
      // openNotificationWithIcon(
      //   'success',
      //   'Success',
      //   'Asset created successfully'
      // );
      setLoading(false);
    } catch (error) {
      setErrorAssetCreation(true);
      // openNotificationWithIcon('error', 'Failed', 'Asset creation failed');
      setLoading(false);
    }
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
        <div className="cta-toolbar">
          <Button
            type="primary"
            onClick={() => setAddNewAssetOpen(!addNewAssetOpen)}
          >
            Create New Asset
          </Button>
        </div>
      </Col>

      <Col span={24}>
        <NCRAssetTable />
      </Col>
      <Drawer
        title="Create New Asset"
        placement="right"
        closable
        onClose={() => setAddNewAssetOpen(!addNewAssetOpen)}
        size="large"
        open={addNewAssetOpen}
      >
        {successfulAssetCreation && (
          <>
            {contextHolder}
            <br />
          </>
        )}

        <Form>
          <Form.Item label="Asset Type">
            <Select
              placeholder="Select Asset Type"
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  assetType: e.target.value,
                })
              }
            >
              <Select.Option value="ATM">ATM</Select.Option>
            </Select>
          </Form.Item>
          <Form.Item label="Manufacturer">
            <Input
              placeholder="Enter Manufacturer Name"
              value={newAsset?.manufacturer}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, manufacturer: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Product ID">
            <Input
              placeholder="Product ID"
              value={newAsset?.productId}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, productId: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Serial Number">
            <Input
              placeholder="Enter Serial Number"
              value={newAsset?.serialNbr}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, serialNbr: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Owner">
            <Input
              placeholder="Enter Owner"
              value={newAsset?.owner}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, owner: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Contract">
            <Input
              placeholder="Enter Contract Number"
              value={newAsset?.contract}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, contract: e.target.value });
              }}
            />
          </Form.Item>

          {/* <Form.Item label="Expected Address">
            <Input placeholder="Address 1" />
            <Input placeholder="Address 2" />
            <Input placeholder="City" />
            <Select placeholder="State">
              <Select.Option value="1">State</Select.Option>
              <Select.Option value="2">Option 2</Select.Option>
              <Select.Option value="3">Option 3</Select.Option>
            </Select>
            <Input placeholder="Zip" />
          </Form.Item> */}
          {/* <Form.Item label="Currently at destination?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
            </Radio.Group>
          </Form.Item> */}
          <Form.Item label="Is it retired?">
            <Radio.Group
              onChange={(e) =>
                setNewAsset({ ...newAsset!, retired: e.target.value })
              }
            >
              <Radio value="true">Yes</Radio>
              <Radio value="false">No</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item label="Is it active">
            <Radio.Group
              onChange={(e) =>
                setNewAsset({ ...newAsset!, active: e.target.value })
              }
            >
              <Radio value="true">Yes</Radio>
              <Radio value="false">No</Radio>
            </Radio.Group>
          </Form.Item>
          <Button
            onClick={() => onCreateAsset()}
            loading={loading}
            type="primary"
          >
            Initialize ATM
          </Button>
        </Form>
        {/* <Divider>or </Divider>
         <h3>Upload ATM</h3>
        <p>
          Upload a CSV file with the following headers: Manufacturer, Product
          ID, Serial Number, Service Provider, Expected Address, Currently at
          destination?
        </p>
        <Dragger {...props} height={200}>
          <p className="ant-upload-drag-icon">
            <InboxOutlined />
          </p>
          <p className="ant-upload-text">
            Click or drag file to this area to upload
          </p>
          <p className="ant-upload-hint">
            Support for a single or bulk upload. Strictly prohibit from
            uploading company data or other band files
          </p>
        </Dragger> */}
      </Drawer>
    </Row>
  );
};

export default NCRAssets;
