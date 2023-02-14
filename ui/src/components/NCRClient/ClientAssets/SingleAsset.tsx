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
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [openPendingTasksAssetsModal, setOpenPendingTaskAssetsModal] =
    useState(false);
  const [openUpdateAssetLocationModal, setOpenUpdateAssetLocationModal] =
    useState(false);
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
      <Col span={24}>
        <div className="asset-cta-toolbar">
          <Button
            className="updateAssetButton"
            type="primary"
            size="large"
            onClick={() => setOpenPendingTaskAssetsModal(true)}
          >
            Pending Tasks
          </Button>
          <Button
            className="updateAssetButton"
            type="primary"
            size="large"
            onClick={() => setOpenUpdateAssetModal(true)}
          >
            Update Asset
          </Button>
          <Button
            className="updateAssetButton"
            type="primary"
            size="large"
            onClick={() => setOpenUpdateAssetLocationModal(true)}
          >
            Update Location
          </Button>
          <Button
            className="updateAssetButton"
            type="primary"
            size="large"
            onClick={() => setOpenRetireAssetModal(true)}
          >
            Retire Asset
          </Button>
        </div>
      </Col>
      <Col span={6}>
        <Card title="Asset Information">
          <ul className="AssetPropsList">
            <li>
              <p>
                <span>ID: </span>
                {singleAssetInfo.id}
              </p>
            </li>
            <li>
              <p>
                <span>Item Instance: </span>
                {singleAssetInfo.itemInstance}
              </p>
            </li>
            <li>
              <p>
                <span>Manufacturer: </span>
                {singleAssetInfo.manufacturer}
              </p>
            </li>
            <li>
              <p>
                <span>Product ID: </span>
                {singleAssetInfo.productId}
              </p>
            </li>
            <li>
              <p>
                <span>Serial Number: </span>
                {singleAssetInfo.serialNumber}
              </p>
            </li>
            <li>
              <p>
                <span>Software Key ID: </span>
                {singleAssetInfo.softwareKeyId}
              </p>
            </li>
            <li>
              <p>
                <span>Owner: </span>
                {singleAssetInfo.owner}
              </p>
            </li>
            <li>
              <p>
                <span>Retired: </span>
                {singleAssetInfo.isRetired}
              </p>
            </li>
            <li>
              <p>
                <span>Contract ID: </span>
                {singleAssetInfo.contractId}
              </p>
            </li>
            <li>
              <p>
                {' '}
                <span>Status: </span>
                {singleAssetInfo.status}
              </p>
            </li>
            <li>
              <p>
                <span>Created: </span>
                {singleAssetInfo.createdAt}
              </p>
            </li>
            <li>
              <p>
                <span>Updated: </span>
                {singleAssetInfo.updatedAt}
              </p>
            </li>
            <li>
              <p>
                <span>Active: </span>
                {singleAssetInfo.isActive.toString()}
              </p>
            </li>
          </ul>
        </Card>
      </Col>
      <Col span={18}>
        <Card title="Move History">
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
          <Button
            key="back"
            size="large"
            onClick={() => setOpenUpdateAssetModal(false)}
          >
            Cancel
          </Button>,
          <Button key="submit" type="primary" size="large">
            Update Asset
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
            <Input
              placeholder="Enter Serial Number"
              value="NYC-12345678"
              disabled
            />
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
      <Modal
        title="Retire Asset"
        open={openRetireAssetModal}
        onCancel={() => setOpenRetireAssetModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenRetireAssetModal(false)}
          >
            Cancel
          </Button>,
          <Button key="submit" type="primary" size="large">
            Retire Asset
          </Button>,
        ]}
      >
        Are you sure you want to Remove these ATM(s)? This action will remove
        the selected ATMs and all associated information from the ledger. If you
        wish to Retire any ATMs, select Update ATM and set Retired to True. This
        action cannot be undone!
      </Modal>{' '}
      <Modal
        title="Update Location"
        open={openUpdateAssetLocationModal}
        onCancel={() => setOpenUpdateAssetLocationModal(false)}
      >
        <Form>
          <Form.Item label="Location">
            <Input placeholder="Enter Location" />
          </Form.Item>
          <Form.Item label="Geo Location Co-ordinates">
            <Input placeholder="Enter Geo Co-Ordinates" />
          </Form.Item>
          <Form.Item label="Address">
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
        </Form>
      </Modal>
    </Row>
  );
};

export default SingleAsset;
