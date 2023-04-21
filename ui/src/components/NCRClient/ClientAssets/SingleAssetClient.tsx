/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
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
  Tag,
  Empty,
} from 'antd';
import { LatLngTuple } from 'leaflet';
import { Link, useNavigate } from 'react-router-dom';

import ContractsService from '../../../APIServices/ContractsService';
import './SingleAssetClient.scss';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import * as ROUTES from '../../../Routes/Routes';
import AssetActionHistory from '../../AssetActionHistory/AssetActionHistory';
import AssetActions from '../../AssetActions/AssetActions';
import AssetLocationHistory from '../../AssetLocationHistory/AssetLocationHistory';
import AssetMap from '../../AssetMap/AssetMap';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
import NCRContractsTable from '../../NCR/NCRContractsTable/NCRContractsTable';
import NCRServicesTable from '../../NCR/NCRServicesTable/NCRServicesTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const SingleAssetClient = () => {
  const [current, setCurrent] = useState('action-required');
  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [singleAsset, setSingleAsset] = useState<AssetType>()!;
  const assetID: string = window.location.pathname.split('/').pop()!;
  const [successfulAlert, setSuccessfulAlert] = useState(false);
  const [errorAlert, setErrorAlert] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const contractID: string = window.location.pathname.split('/').pop()!;
  const [loadingServices, setLoadingServices] = useState(false);
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);

  const [updated, setUpdated] = useState(false);
  const navigate = useNavigate();
  const axiosPrivate = useAxiosPrivate();

  const fetchAssetData = async () => {
    setLoadingServices(true);
    try {
      await ContractsService.getAllActiveContractServices(contractID!).then(
        (response) => {
          if (response.data.length >= 0) {
            setSuccessfulAssetCreation(true);
            setErrorAssetCreation(false);
            setServiceData(response.data);
            setLoadingServices(false);
          } else {
            setSuccessfulAssetCreation(false);
            setErrorAssetCreation(true);
            setLoadingServices(false);
          }
        }
      );
    } catch (error) {
      console.log(error);
    }
  };
  const openViewContracts = (contractData: [ContractType]) => {
    setAssetContracts(contractData);
    setOpenContractsModal(true);
  };

  const onChange = (e: any) => {
    setCurrent(e.key);
  };
  const fetchSingleAsset = async () => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `/assets/${assetID}`,
      }).then((response) => {
        setSingleAsset(response.data);
        fetchAssetData();
      });
    } catch (error) {
      console.log(error);
    }
  };

  const items: TabsProps['items'] = [
    {
      label: 'Action Required',
      key: 'action-required',
      children: <AssetActions singleAsset={singleAsset} />,
    },
    {
      label: 'Pending Tasks',
      key: 'pending-tasks',
      children: (
        <AssetPendingTasks
          assetID={singleAsset?.id!}
          tab={current}
          getSingleAsset={fetchSingleAsset}
        />
      ),
    },
    {
      label: 'Entitlements',
      key: 'asset-services',
      children: <NCRServicesTable tableData={singleAsset?.services!} />,
    },
    {
      label: 'Asset History',
      key: 'asset-history',
      children: <AssetActionHistory singleAsset={singleAsset!} tab={current} />,
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: (
        <AssetLocationHistory singleAsset={singleAsset!} tab={current} />
      ),
    },
  ];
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

  useEffect(() => {
    fetchSingleAsset();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const deleteAsset = async () => {
    setLoadingDelete(true);
    try {
      axiosPrivate({
        method: 'DELETE',
        url: `/assets/${assetID}`,
      }).then((response) => {
        setTimeout(() => {
          navigate(`/ncr/assets/`);
          setLoadingDelete(false);
        }, 3000);
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset deletion successful'
        );
      });
    } catch (error) {
      setLoadingDelete(false);
      openNotificationWithIcon('error', 'Failed', 'Asset deletion failed');
      console.log(error);
    }
  };

  const updateAsset = async () => {
    try {
      axiosPrivate({
        method: 'PUT',
        url: `/assets/${assetID}`,
        params: {
          asset: singleAsset,
        },
      }).then((response) => {
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset update submitted for review'
        );
        setLoading(false);
        setUpdated(true);
        fetchSingleAsset();
      });
    } catch (error) {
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

  const contractsAction = (data: any) => {
    if (data?.length >= 2) {
      return (
        <Button
          type="primary"
          size="small"
          onClick={() => openViewContracts(data!)}
        >
          View Contracts
        </Button>
      );
    }
    if (data?.length === 1) {
      return data?.map((contract: any) => {
        return (
          <Tag color="blue" key={contract.id}>
            {contract.contractNbr}
          </Tag>
        );
      });
    }
    return (
      <Tag color="volcano" key={1}>
        No Contract
      </Tag>
    );
  };

  return (
    <Row gutter={20} className="h-full">
      {contextHolder}
      {/* <Col span={24}>
        <Breadcrumb style={{ margin: '16px 0' }}>
          <Breadcrumb.Item>
            <Link to={ROUTES.DASHBOARD_NCR_CLIENT}>Home</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>
            <Link to={`${ROUTES.DASHBOARD_NCR_CLIENT}/${ROUTES.ASSETS}`}>
              Assets
            </Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>Asset: {singleAsset?.id}</Breadcrumb.Item>
        </Breadcrumb>
      </Col> */}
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
      <Col span={4}>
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
                {singleAsset?.site?.addressLine1}, {singleAsset?.site?.city},{' '}
                {singleAsset?.site?.state},{singleAsset?.site?.postalCode},{' '}
                {singleAsset?.site?.country}
              </p>
            </li>
            <li>
              <p>
                <span>Retired: </span>
                {singleAsset?.retired ? 'True' : 'False'}
              </p>
            </li>
            <li>
              <p>
                <span>Contracts: </span>
                {contractsAction(singleAsset?.contracts)}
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
                {convertDate(singleAsset?.createdAt)}
              </p>
            </li>
            <li>
              <p>
                <span>Last Updated: </span>
                {convertDate(singleAsset?.updatedAt)}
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
      <Col span={20}>
        <Tabs
          defaultActiveKey="1"
          className="custom-tabs"
          onTabClick={(key) => onChange(key)}
          items={items}
          activeKey={current}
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
          {/* <Form.Item label="Geo Tag">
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
            <Input
              placeholder="State"
              value={singleAsset?.state}
              onChange={(e) =>
                setSingleAsset({
                  ...singleAsset!,
                  state: e.target.value,
                })
              }
            />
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
          </Form.Item> */}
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
      <Modal
        title="Asset Contracts"
        open={openContractsModal}
        onCancel={() => setOpenContractsModal(false)}
        width="80%"
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenContractsModal(false)}
          >
            Close
          </Button>,
        ]}
      >
        <NCRContractsTable
          tableData={assetContracts}
          isCustomer
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'contractNbr', value: 'Contract Number' },
          ]}
        />
      </Modal>
    </Row>
  );
};

export default SingleAssetClient;
