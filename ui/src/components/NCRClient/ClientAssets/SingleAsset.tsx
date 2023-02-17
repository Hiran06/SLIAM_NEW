import React, { useEffect, useState } from 'react';

import { ArrowLeftOutlined } from '@ant-design/icons';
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
  Drawer,
  Tabs,
  TabsProps,
} from 'antd';
import { LatLngTuple } from 'leaflet';
import { Link } from 'react-router-dom';

import { asset1MoveHistory } from './SampleAssetData/SampleAssets';
import './SingleAsset.scss';
import { AssetType } from '../../../models/AssetType';
import * as ROUTES from '../../../routes/Routes';
import AssetsService from '../../../services/AssetsService';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';
import AssetServices from '../../AssetServices/AssetServices';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';

const SingleAsset = () => {
  const [current, setCurrent] = useState('mail');
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [openPendingTasksAssetsModal, setOpenPendingTaskAssetsModal] =
    useState(false);
  const [openUpdateAssetLocationModal, setOpenUpdateAssetLocationModal] =
    useState(false);
  const [singleAsset, setSingleAsset] = useState<AssetType>()!;
  const assetID: string = window.location.pathname.split('/').pop()!;
  const moveHistory = asset1MoveHistory;
  const items: TabsProps['items'] = [
    // {
    //   label: 'Asset Pending Tasks',
    //   key: 'pending-tasks',
    //   children: <AssetPendingTasks />,
    // },
    {
      label: 'Asset Services',
      key: 'asset-services',
      children: <AssetServices />,
    },
  ];

  const onChange = (e: any) => {
    setCurrent(e.key);
  };
  useEffect(() => {
    const fetchSingleAsset = async () => {
      try {
        const response = await AssetsService.getAssetByID(assetID);
        setSingleAsset(response.data);
        console.log(response);
      } catch (error) {
        console.log(error);
      }
    };
    fetchSingleAsset();
  }, [assetID, setSingleAsset]);

  const deleteAsset = async () => {
    try {
      const response = await AssetsService.deleteAsset(assetID);
      console.log(response);
    } catch (error) {
      console.log(error);
    }
  };

  const updateAsset = async () => {
    try {
      const response = await AssetsService.updateAsset(assetID, {
        id: 'd89262f2-4f41-4f44-b118-c183b9052b28',
        assetType: 'NCR 7167',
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
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Breadcrumb style={{ margin: '16px 0' }}>
          <Breadcrumb.Item>
            <Link to={ROUTES.DASHBOARD_NCR}>Home</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>
            <Link to={`${ROUTES.DASHBOARD_NCR}/${ROUTES.ASSETS}`}>Assets</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>Asset: {singleAsset?.id}</Breadcrumb.Item>
        </Breadcrumb>
      </Col>
      <Col span={24}>
        <div className="asset-cta-toolbar">
          <div className="asset-action-buttons">
            {/* <Button
              className="updateAssetButton"
              type="primary"
              size="large"
              onClick={() => setOpenPendingTaskAssetsModal(true)}
            >
              Pending Tasks
            </Button> */}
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
        </div>
      </Col>
      <Col span={8}>
        <Card title="Asset Information">
          <ul className="AssetPropsList">
            <li>
              <p>
                <span>ID: </span>
                {singleAsset?.id}
              </p>
            </li>
            <li>
              <p>
                <span>Item Instance: </span>
                {singleAsset?.itemInstance}
              </p>
            </li>
            <li>
              <p>
                <span>Manufacturer: </span>
                {singleAsset?.manufacturer}
              </p>
            </li>
            <li>
              <p>
                <span>Product ID: </span>
                {singleAsset?.productId}
              </p>
            </li>
            <li>
              <p>
                <span>Serial Number: </span>
                {singleAsset?.serialNbr}
              </p>
            </li>
            <li>
              <p>
                <span>Software Key ID: </span>
                {singleAsset?.softwareKeyId}
              </p>
            </li>
            <li>
              <p>
                <span>Owner: </span>
                {singleAsset?.owner}
              </p>
            </li>
            <li>
              <p>
                <span>Retired: </span>
                {singleAsset?.retired}
              </p>
            </li>
            <li>
              <p>
                <span>Contract ID: </span>
                {singleAsset?.contract}
              </p>
            </li>
            <li>
              <p>
                {' '}
                <span>Status: </span>
                {singleAsset?.status}
              </p>
            </li>
            <li>
              <p>
                <span>Created: </span>
                {singleAsset?.createdAt}
              </p>
            </li>
            <li>
              <p>
                <span>Last Updated: </span>
                {singleAsset?.updatedAt}
              </p>
            </li>
            <li>
              <p>
                <span>Active: </span>
                {singleAsset?.active}
              </p>
            </li>
          </ul>
        </Card>
      </Col>
      <Col span={16}>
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
        <Tabs
          defaultActiveKey="1"
          className="light-tabs"
          items={items}
          onChange={(e) => onChange}
        />
        <br />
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
          <Button
            key="submit"
            type="primary"
            size="large"
            onClick={() => updateAsset()}
          >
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
          <Button
            key="submit"
            type="primary"
            size="large"
            danger
            onClick={() => deleteAsset()}
          >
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
