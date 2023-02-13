import React, { useEffect, useState } from 'react';

import {
  Button,
  Card,
  Col,
  Row,
  Table,
  Modal,
  Form,
  Input,
  Radio,
  Select,
  Breadcrumb,
} from 'antd';
import { LatLngTuple } from 'leaflet';

import './SingleAsset.scss';
import {
  Asset,
  asset1,
  asset1MoveHistory,
  asset2,
  asset2MoveHistory,
  asset3,
  asset3MoveHistory,
  asset4,
  asset4MoveHistory,
} from './SampleAssetData/SampleAssets';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';

const SingleAsset = () => {
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer').then((response) =>
      response.json()
    );
  };
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const singleAssetInfo = asset1;

  const moveHistory = asset1MoveHistory;

  const currentServices = [
    {
      key: '1',
      serviceno: '6622-2000-6000',
      servicetype: 'Break Fix',
      start: '2021-12-01',
      end: '2023-12-01',
    },
    {
      key: '2',
      serviceno: '1234-5678-9101',
      servicetype: 'Software Update',
      start: '2022-01-01',
      end: '2024-01-01',
    },
    {
      key: '3',
      serviceno: '9876-5432-1111',
      servicetype: 'Service A',
      start: '2022-01-01',
      end: '2024-01-01',
    },
    {
      key: '4',
      serviceno: '9625-5432-5678',
      servicetype: 'Service B',
      start: '2022-04-01',
      end: '2023-04-01',
    },
    {
      key: '5',
      serviceno: '9612-3456-7890',
      servicetype: 'Service C',
      start: '2022-05-01',
      end: '2024-05-01',
    },
  ];
  const pastServices = [
    {
      key: '1',
      serviceno: '6622-2000-6000',
      servicetype: 'Break Fix',
      start: '2021-12-01',
      end: '2022-12-01',
    },
    {
      key: '2',
      serviceno: '1029-3847-5665',
      servicetype: 'Service D',
      start: '2022-01-01',
      end: '2023-01-01',
    },
    {
      key: '3',
      serviceno: '5647-3829-1001',
      servicetype: 'Service E',
      start: '2020-01-01',
      end: '2021-01-01',
    },
  ];

  const columns = [
    {
      title: 'Service Number',
      dataIndex: 'serviceno',
      key: 'serviceno',
    },
    {
      title: 'Service Type',
      dataIndex: 'servicetype',
      key: 'servicetype',
    },
    {
      title: 'Start Date',
      dataIndex: 'start',
      key: 'start',
    },
    {
      title: 'End Date',
      dataIndex: 'end',
      key: 'end',
    },
  ];

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Breadcrumb style={{ margin: '16px 0' }}>
          <Breadcrumb.Item>Home</Breadcrumb.Item>
          <Breadcrumb.Item>Assets</Breadcrumb.Item>
          <Breadcrumb.Item>Asset Name</Breadcrumb.Item>
        </Breadcrumb>
      </Col>
      <Col span={6}>
        <Card>
          <h1 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
            <b>Asset Information</b>
          </h1>
          <ul className="AssetPropsList">
            <li>ID: {singleAssetInfo.id}</li>
            <li>Item Instance: {singleAssetInfo.itemInstance}</li>
            <li>Manufacturer: {singleAssetInfo.manufacturer}</li>
            <li>Product ID: {singleAssetInfo.productId}</li>
            <li>Serial Number: {singleAssetInfo.serialNumber}</li>
            <li>Software Key ID: {singleAssetInfo.softwareKeyId}</li>
            <li>Owner: {singleAssetInfo.owner}</li>
            <li>Retired: {singleAssetInfo.isRetired}</li>
            <li>Contract ID: {singleAssetInfo.contractId}</li>
            <li>Status: {singleAssetInfo.status}</li>
            <li>Created: {singleAssetInfo.createdAt}</li>
            <li>Updated: {singleAssetInfo.updatedAt}</li>
            <li>Active: {singleAssetInfo.isActive.toString()}</li>
          </ul>
          <Button
            className="updateAssetButton"
            onClick={() => setOpenUpdateAssetModal(true)}
          >
            Update Asset
          </Button>
        </Card>
      </Col>
      <Col span={18}>
        <Card>
          <h5 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
            <b>Move History</b>
          </h5>
          <AssetMap
            redData={moveHistory.reconLocations}
            blueData={moveHistory.pastLocations}
            greenData={moveHistory.currentLocation}
          />
        </Card>
      </Col>
      <Col span={24}>
        <br />
        <Card title="Services">
          <h3 style={{ fontSize: 'large', color: '#5a5a5a' }}>
            Current Services
          </h3>
          <Table
            dataSource={currentServices}
            columns={columns}
            pagination={false}
          />
          <br />
          <h4 style={{ fontSize: 'large', color: '#5a5a5a' }}>Past Services</h4>
          <Table
            dataSource={pastServices}
            columns={columns}
            pagination={false}
          />
        </Card>
      </Col>
      <Modal
        title="Update Asset"
        open={openUpdateAssetModal}
        onCancel={() => setOpenUpdateAssetModal(false)}
        footer={[
          <Button key="back" onClick={() => setOpenUpdateAssetModal(false)}>
            Cancel
          </Button>,
          <Button key="submit" type="primary">
            Update
          </Button>,
        ]}
      >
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
          <Form.Item label="Retire ATM?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item label="Currently at destination?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
            </Radio.Group>
          </Form.Item>
        </Form>
      </Modal>
    </Row>
  );
};

export default SingleAsset;
