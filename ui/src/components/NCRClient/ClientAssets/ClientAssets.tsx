import React, { useState } from 'react';

import {
  Row,
  Col,
  Button,
  Alert,
  Drawer,
  Form,
  Input,
  Radio,
  Select,
} from 'antd';

import AssetTable from '../../AssetTable/AssetTable';

const NCRClientAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loading, setLoading] = useState(false);

  const onCreateAsset = () => {
    setLoading(true);
    try {
      setTimeout(() => {
        setSuccessfulAssetCreation(true);
        setLoading(false);
      }, 1000);
      setSuccessfulAssetCreation(false);
    } catch (error) {
      setErrorAssetCreation(true);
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
        <AssetTable />
      </Col>{' '}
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
            <Alert
              message="Asset Created Successfully"
              type="success"
              banner
              closable
              afterClose={() => setSuccessfulAssetCreation(false)}
            />
            <br />
          </>
        )}
        <Form>
          <Form.Item label="Manufacturer">
            <Input placeholder="Enter Manufacturer Name" />
          </Form.Item>
          <Form.Item label="Product ID">
            <Input placeholder="Product ID" />
          </Form.Item>
          <Form.Item label="Serial Number">
            <Input placeholder="Enter Serial Number" />
          </Form.Item>
          <Form.Item label="Service Provider">
            <Input placeholder="Enter Service Provider" />
          </Form.Item>
          <Form.Item label="Expected Address">
            <Input placeholder="Address 1" />
            <Input placeholder="Address 2" />
            <Input placeholder="City" />
            <Select placeholder="State">
              <Select.Option value="1">State</Select.Option>
              <Select.Option value="2">Option 2</Select.Option>
              <Select.Option value="3">Option 3</Select.Option>
            </Select>
            <Input placeholder="Zip" />
          </Form.Item>
          <Form.Item label="Currently at destination?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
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
      </Drawer>
    </Row>
  );
};

export default NCRClientAssets;
