/* eslint-disable react-hooks/exhaustive-deps */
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
  notification,
} from 'antd';
import { LatLngTuple } from 'leaflet';
import { Link, useNavigate } from 'react-router-dom';

import { asset1MoveHistory } from './SampleAssetData/SampleAssets';
import states from '../../../assets/dataStates';
import './SingleAsset.scss';
import { AssetType } from '../../../models/AssetType';
import * as ROUTES from '../../../routes/Routes';
import AssetsService from '../../../services/AssetsService';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';
import AssetServices from '../../AssetServices/AssetServices';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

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
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const [deleteMessage, setDeleteMessage] = useState(
    ' Are you sure you want to Delete this contract? This action will remove the selected contract and all associated information from the ledger. If you wish to cancel any Contracts this action cannot be undone!'
  );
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

  const onChange = (e: any) => {
    setCurrent(e.key);
  };
  const fetchSingleAsset = async () => {
    try {
      const response = await AssetsService.getAssetByID(assetID);
      setSingleAsset(response.data);
    } catch (error) {
      console.log(error);
    }
  };
  useEffect(() => {
    fetchSingleAsset();
  }, []);

  const deleteAsset = async () => {
    try {
      const response = await AssetsService.deleteAsset(assetID);
      setLoading(true);
      setDeleteMessage('Contract asset successfully');
      setTimeout(() => {
        navigate(`/ncr/assets/`);
      }, 5000);
      return response;
    } catch (error) {
      setLoading(false);
      console.log(error);
    }
  };

  const updateAsset = async () => {
    try {
      const response = await AssetsService.updateAsset(assetID, singleAsset!);
      setSingleAsset(response.data);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset update successfully'
      );
      setLoading(false);
      return response;
    } catch (error) {
      openNotificationWithIcon('error', 'Failed', 'Asset update failed');
      setLoading(false);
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
                <span>Address: </span>
                {singleAsset?.address?.addressLine1},
                {singleAsset?.address?.addressLine2},
                {singleAsset?.address?.city}, {singleAsset?.address?.state},
                {singleAsset?.address?.postalCode},{' '}
                {singleAsset?.address?.country}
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
                {singleAsset?.active ? 'Active' : 'Inactive'}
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
      <Drawer
        title="Update Asset"
        open={openUpdateAssetModal}
        placement="right"
        size="large"
        closable
        onClose={() => setOpenUpdateAssetModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenUpdateAssetModal(false)}
          >
            Cancel
          </Button>,
          <Button
            style={{ marginLeft: '10px' }}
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
            <Input
              placeholder="Enter Manufacturer Name"
              value={singleAsset?.manufacturer}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  manufacturer: e.target.value,
                })
              }
            />
          </Form.Item>
          <Form.Item label="Product ID">
            <Input
              placeholder="Product ID"
              value={singleAsset?.productId}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  productId: e.target.value,
                })
              }
            />
          </Form.Item>
          <Form.Item label="Geo Tag">
            <Input
              placeholder="Geo Tag"
              value={singleAsset?.geotag}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  geotag: e.target.value,
                })
              }
            />
          </Form.Item>
          <Form.Item label="Owner">
            <Input
              placeholder="Owner"
              value={singleAsset?.owner}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  owner: e.target.value,
                })
              }
            />
          </Form.Item>
          <Form.Item label="Serial Number">
            <Input
              placeholder="Enter Serial Number"
              value="NYC-12345678"
              disabled
            />
          </Form.Item>

          <Form.Item label="Expected Address">
            <Input
              placeholder="Address 1"
              value={singleAsset?.address?.addressLine1}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  address: {
                    ...singleAsset?.address,
                    addressLine1: e.target.value,
                  },
                })
              }
            />
            <Input
              placeholder="Address 2"
              value={singleAsset?.address?.addressLine2}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  address: {
                    ...singleAsset?.address,
                    addressLine2: e.target.value,
                  },
                })
              }
            />
            <Input
              placeholder="City"
              value={singleAsset?.address?.city}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  address: {
                    ...singleAsset?.address,
                    city: e.target.value,
                  },
                })
              }
            />
            <Select
              placeholder="State"
              value={singleAsset?.address?.state}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  address: {
                    ...singleAsset?.address,
                    state: e,
                  },
                })
              }
            >
              {states.map((state: any) => (
                <Select.Option
                  key={state.abbreviation}
                  value={state.abbreviation}
                >
                  {state.name}
                </Select.Option>
              ))}
            </Select>
            <Input placeholder="Zip" />
          </Form.Item>
          <Form.Item label="Is Active?">
            <Radio.Group
              value={singleAsset?.active}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  active: e.target.value,
                })
              }
            >
              <Radio value="true">Yes</Radio>
              <Radio value="false">No</Radio>
            </Radio.Group>
          </Form.Item>
        </Form>
      </Drawer>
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
            loading={loading}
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
      {/* <Modal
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
      </Modal> */}
    </Row>
  );
};

export default SingleAsset;
