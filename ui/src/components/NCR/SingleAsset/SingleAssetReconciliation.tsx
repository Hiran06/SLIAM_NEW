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
  RadioChangeEvent,
  Space,
} from 'antd';
import { LatLngTuple } from 'leaflet';
import { Link, useLocation, useNavigate } from 'react-router-dom';

import MoveHistoryReconciliationTable from './MoveHistoryReconciliationTable';
import MoveHistoryTable from './MoveHistoryTable';
import { asset1MoveHistory } from './SampleAssetData/SampleAssets';
import AssetsService from '../../../APIServices/AssetsService';
import ContractsService from '../../../APIServices/ContractsService';
import states from '../../../assets/dataStates';
import './SingleAsset.scss';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import * as ROUTES from '../../../Routes/Routes';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';
import AssetServices from '../../AssetServices/AssetServices';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRServicesTable from '../NCRServicesTable/NCRServicesTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const SingleAssetReconciliation = () => {
  const { singleClient } = useClient();
  const [current, setCurrent] = useState('mail');
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [singleAsset, setSingleAsset] = useState<AssetType>()!;
  const assetID: string = window.location.pathname.split('/').pop()!;
  const customerID: string = window.location.pathname.split('/').slice(-3)[0];
  const moveHistory = asset1MoveHistory;
  const [successfulAlert, setSuccessfulAlert] = useState(false);
  const [errorAlert, setErrorAlert] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [moveHistoryData, setMoveHistoryData] = useState<samplePinDataObj[]>();
  const [loadingServices, setLoadingServices] = useState(false);

  const navigate = useNavigate();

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

  const fetchAssetData = async (contractID: string) => {
    setLoadingServices(true);
    try {
      await ContractsService.getAllActiveContractServices(contractID).then(
        (response) => {
          if (response.data.length >= 0) {
            setServiceData(response.data);
            setLoadingServices(false);
          } else {
            setLoadingServices(false);
          }
        }
      );
    } catch (error) {
      console.log(error);
    }
  };

  const onChange = (e: any) => {
    setCurrent(e.key);
  };

  const [value, setValue] = useState(1);
  const onRadioChange = (e: RadioChangeEvent) => {
    setValue(e.target.value);
  };
  const fetchSingleAsset = async () => {
    try {
      const response = await AssetsService.getAssetByID(assetID);
      setSingleAsset(response.data);
      fetchAssetData(response.data.contract.id);
    } catch (error) {
      console.log(error);
    }
  };
  useEffect(() => {
    fetchSingleAsset();
  }, []);

  const deleteAsset = async () => {
    setLoadingDelete(true);
    try {
      const response = await AssetsService.deleteAsset(assetID);
      setSuccessfulAlert(true);
      setTimeout(() => {
        navigate(`/ncr/assets/`);
        setLoadingDelete(false);
      }, 3000);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset deletion successful'
      );

      return response;
    } catch (error) {
      setLoadingDelete(false);
      openNotificationWithIcon('error', 'Failed', 'Asset deletion failed');
      setErrorAlert(true);
      console.log(error);
    }
  };

  const updateAsset = async () => {
    try {
      const response = await AssetsService.updateAsset(assetID, singleAsset!);
      setSingleAsset(response.data);
      setSuccessfulAlert(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset update successfully'
      );
      setLoading(false);
    } catch (error) {
      setSuccessfulAlert(false);
      setErrorAlert(true);
      openNotificationWithIcon('error', 'Failed', 'Asset update failed');
      setLoading(false);
      console.log(error);
    }
  };

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  const convertDate = (date: any) => {
    const datetime = new Date(date);
    return datetime.toLocaleDateString();
  };

  const origLocation = useLocation().pathname;
  const getPath = () => {
    let location = origLocation;

    if (location.includes('/dashboard')) {
      location = '/dashboard';
    } else if (location.includes('/customers')) {
      location = `/ncr/customers/${customerID}`;
    } else {
      location = '/ncr';
    }
    return location;
  };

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
          <Breadcrumb.Item>
            <Link
              to={`${ROUTES.DASHBOARD_NCR}/${ROUTES.ASSETS}/${ROUTES.ASSETS_SINGLE}`}
            >
              Asset: {singleAsset?.id}
            </Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>Reconciliation: </Breadcrumb.Item>
        </Breadcrumb>
      </Col>
      <Col span={8}>
        <Card title="Resolve Reconciliation">
          <ul className="AssetPropsList">
            <li>
              <p>
                <span>Logged Address: </span>
                {moveHistory.reconLocations![0].address}
              </p>
            </li>
            <li>
              <p>
                <span>Reported Address: </span>
                {moveHistory.reconLocations![1].address}
              </p>
            </li>
            <li>
              <Radio.Group onChange={onRadioChange} value={value}>
                <Space direction="vertical">
                  <Radio value={1} style={{ fontSize: 'large' }}>
                    Set asset address to Logged Address
                    <p style={{ fontSize: 'small', color: '#575757' }}>
                      Set address to {moveHistory.reconLocations![0].address}
                    </p>
                  </Radio>
                  <Radio value={2} style={{ fontSize: 'large' }}>
                    Set asset address to Reported Address
                    <p style={{ fontSize: 'small', color: '#575757' }}>
                      Set address to {moveHistory.reconLocations![1].address}
                    </p>
                  </Radio>
                  <Radio value={3} style={{ fontSize: 'large' }}>
                    Set new asset address
                    <p style={{ fontSize: 'small', color: '#575757' }}>
                      Enter new address:
                      <ul>
                        <li>
                          <Input
                            style={{ width: '49.3%', marginRight: '5px' }}
                            placeholder="Address Line 1"
                          />
                          <Input
                            style={{ width: '49.3%' }}
                            placeholder="Address Line 2"
                          />
                        </li>
                        <li>
                          <Input
                            style={{ width: '32.5%', marginRight: '5px' }}
                            placeholder="City"
                          />
                          <Select
                            placeholder="State"
                            style={{ width: '32.5%', marginRight: '5px' }}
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
                          <Input style={{ width: '32.5%' }} placeholder="Zip" />
                        </li>
                        <li>
                          <Input placeholder="Country" />
                        </li>
                      </ul>
                    </p>
                  </Radio>
                  <Radio value={4} style={{ fontSize: 'large' }}>
                    Add additional asset
                    <p style={{ fontSize: 'small', color: '#575757' }}>
                      Add a new asset in either location
                    </p>
                  </Radio>
                </Space>
              </Radio.Group>
            </li>
          </ul>
          <Button
            type="primary"
            onClick={() => navigate(getPath().concat('/assets/', ':id'))}
          >
            Resolve
          </Button>
        </Card>
      </Col>
      <Col span={16}>
        <Card>
          <AssetMap redData={moveHistory.reconLocations} height={576} />
        </Card>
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
        {contextHolder}
        <Form>
          <Form.Item label="Manufacturer">
            <Input
              placeholder="Enter Manufacturer Name"
              value={singleAsset?.manufacturer}
              onChange={(e) => {
                setSingleAsset({
                  ...singleAsset!,
                  manufacturer: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Item Instance">
            <Input
              disabled
              placeholder="Enter Item Instance"
              value={singleAsset?.itemInstance}
              onChange={(e) => {
                setSingleAsset({
                  ...singleAsset!,
                  itemInstance: e.target.value,
                });
              }}
            />
          </Form.Item>

          <Form.Item label="Asset Type">
            <Select
              placeholder="Select Asset Type"
              value={singleAsset?.assetType}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, assetType: 'ATM' });
              }}
            >
              <Select.Option value="ATM">ATM</Select.Option>
            </Select>
          </Form.Item>
          <Form.Item label="Software Key ID">
            <Input
              placeholder="Enter Software Key ID"
              value={singleAsset?.softwareKeyId}
              onChange={(e) => {
                setSingleAsset({
                  ...singleAsset!,
                  softwareKeyId: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Retired" hidden>
            <Input
              value={singleAsset?.retired === false ? 'false' : 'true'}
              hidden
            />
          </Form.Item>

          <Form.Item label="Product ID">
            <Input
              placeholder="Product ID"
              disabled
              value={singleAsset?.productId}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, productId: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Serial Number">
            <Input
              placeholder="Enter Serial Number"
              disabled
              value={singleAsset?.serialNbr}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, serialNbr: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Owner">
            <Input
              placeholder="Enter Owner"
              value={singleAsset?.owner}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, owner: e.target.value });
              }}
            />
          </Form.Item>

          <Form.Item label="Status">
            <Input
              placeholder="Enter Status"
              value={singleAsset?.status}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, status: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Geo Tag">
            <Input
              placeholder="Enter Geo Tag"
              value={singleAsset?.geotag}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, geotag: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Expected Address">
            <Input
              placeholder="Address 1"
              value={singleAsset?.addressLine1}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  addressLine1: e.target.value,
                })
              }
            />
            <Input
              placeholder="City"
              value={singleAsset?.city}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  city: e.target.value,
                })
              }
            />
            <Select
              placeholder="State"
              value={singleAsset?.state}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  state: e,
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
            <Input
              placeholder="Zip Code"
              value={singleAsset?.postalCode}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  postalCode: e.target.value,
                })
              }
            />
            <Input
              placeholder="Province"
              value={singleAsset?.province}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  province: e.target.value,
                })
              }
            />
            <Input
              placeholder="Country"
              value={singleAsset?.country}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  country: e.target.value,
                })
              }
            />
          </Form.Item>
          {/* <Form.Item label="Contract">
            <Input
              placeholder="Enter Contract Number"
              value={singleAsset?.contract}
              onChange={(e) => {
                setSingleAsset({ ...singleAsset!, contract: e.target.value });
              }}
            />
          </Form.Item> */}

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
          <Form.Item label="Is it active">
            <Radio.Group
              value={singleAsset?.active}
              onChange={(e) =>
                setSingleAsset({ ...singleAsset!, active: e.target.value })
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
            loading={loadingDelete}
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

export default SingleAssetReconciliation;
