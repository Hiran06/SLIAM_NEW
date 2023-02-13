import React, { useState } from 'react';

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
} from 'antd';

import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import './NCRAssets.scss';

const NCRAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loading, setLoading] = useState(false);

  const onCreateAsset = () => {
    console.log('Create Asset');
    setLoading(true);
    try {
      setTimeout(() => {
        setSuccessfulAssetCreation(true);
        setLoading(false);
      }, 1000);
      setSuccessfulAssetCreation(false);
    } catch (error) {
      console.log(error);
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
          <Alert
            message="Success Text"
            description="Success Description Success Description Success Description"
            type="success"
            banner
          />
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

export default NCRAssets;
