/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { ArrowLeftOutlined, BellFilled, BellOutlined } from '@ant-design/icons';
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
import { LatLngTuple, map } from 'leaflet';
import { Link, useNavigate } from 'react-router-dom';

import MoveHistoryTable from './MoveHistoryTable';
import { moveHistory1 } from './SampleMoveHistory';
import { reconSite1, reconSite2 } from './SampleReconData';
import AssetsService from '../../../APIServices/AssetsService';
import ContractsService from '../../../APIServices/ContractsService';
import states from '../../../assets/dataStates';
import './SingleAsset.scss';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetMoveHistoryType } from '../../../models/AssetMoveHistoryType';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import { SiteType } from '../../../models/SiteType';
import * as ROUTES from '../../../Routes/Routes';
import AssetActionHistory from '../../AssetActionHistory/AssetActionHistory';
import AssetLocationHistory from '../../AssetLocationHistory/AssetLocationHistory';
import AssetMap from '../../AssetMap/AssetMap';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';
import NCRServicesTable from '../NCRServicesTable/NCRServicesTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const SingleAsset = () => {
  const { singleClient } = useClient();
  const [current, setCurrent] = useState('pending-tasks');
  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [mapReconData, setMapReconData] = useState<samplePinDataObj[]>([]);
  const [tableData, setTableData] = useState<SiteType[]>([]);
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [singleAsset, setSingleAsset] = useState<AssetType>()!;
  const assetID: string = window.location.pathname.split('/').pop()!;
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [loadingServices, setLoadingServices] = useState(false);
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const [updated, setUpdated] = useState(false);
  const navigate = useNavigate();

  const fetchAssetData = async (contractID: string) => {
    setLoadingServices(true);
    if (contractID !== undefined) {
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
    }
  };

  const convertGeotagData = (geotagPoint: string | undefined) => {
    const geotagPoint2 = geotagPoint || ['0', ' 0'];
    const latLon: LatLngTuple = [
      Number(geotagPoint2[0]),
      Number(geotagPoint2[1].substring(1)),
    ];
    return latLon;
  };
  const getSingleAssetLocationData = (sites: any) => {
    const newAssetsList: samplePinDataObj[] = [];
    // eslint-disable-next-line
    const asset: AssetType = sites!;
    newAssetsList.push({
      address: ''.concat(
        asset.site?.addressLine1!,
        ', ',
        asset.site?.city!,
        ', ',
        asset.site?.state!,
        ' ',
        asset.site?.postalCode!,
        ', ',
        asset.site?.country!
      ),
      serial: asset.serialNbr!,
      id: asset.id!,
      coords: convertGeotagData(asset.site?.geotag),
    });
    setMapData(newAssetsList);
    return newAssetsList;
  };

  const getAssetReconciliationData = (sites: any) => {
    const newAssetsList: samplePinDataObj[] = [];
    // eslint-disable-next-line
    const assetsList: SiteType[] = sites!;
    for (let i = 0; i < assetsList?.length; i += 1) {
      newAssetsList.push({
        address: ''.concat(
          assetsList[i].addressLine1!,
          ', ',
          assetsList[i].city!,
          ', ',
          assetsList[i].state!,
          ' ',
          assetsList[i].postalCode!,
          ', ',
          assetsList[i].country!
        ),
        serial: singleAsset?.serialNbr!,
        id: singleAsset?.id!,
        coords: convertGeotagData(assetsList[i].geotag),
      });
    }
    setMapReconData(newAssetsList);
    return newAssetsList;
  };

  const fetchSingleAsset = async () => {
    try {
      const response = await AssetsService.getAssetByID(assetID);
      setSingleAsset(response.data);
      getSingleAssetLocationData(response.data);
      getAssetReconciliationData([reconSite1, reconSite2]);
      fetchAssetData(response.data.contract.id);
    } catch (error) {
      console.log(error);
    }
  };

  const items: TabsProps['items'] = [
    {
      label: 'Pending Tasks',
      key: 'pending-tasks',
      children: (
        <AssetPendingTasks
          assetID={singleAsset?.id!}
          tab={current}
          getSingleAsset={fetchSingleAsset}
          updated={updated}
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
      children: (
        <AssetActionHistory
          mapData={mapData!}
          singleAsset={singleAsset!}
          tab={current}
        />
      ),
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: (
        <AssetLocationHistory
          mapData={mapData!}
          reconMapData={mapReconData!}
          singleAsset={singleAsset!}
          tab={current}
        />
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

  const onChange = (tabID: any) => {
    setCurrent(tabID);
  };

  useEffect(() => {
    fetchSingleAsset();
  }, []);

  const deleteAsset = async () => {
    setLoadingDelete(true);
    try {
      const response = await AssetsService.deleteAsset(assetID);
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
      console.log(error);
    }
  };

  const updateAsset = async () => {
    try {
      const response = await AssetsService.updateAsset(assetID, singleAsset!);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset update submitted for review'
      );
      setLoading(false);
      setUpdated(true);
      fetchSingleAsset();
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
  const openViewContracts = (contractData: [ContractType]) => {
    setAssetContracts(contractData);
    setOpenContractsModal(true);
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
      {/* <Col span={24}>
        <Breadcrumb style={{ margin: '16px 0' }}>
          <Breadcrumb.Item>
            <Link to={ROUTES.DASHBOARD_NCR}>Home</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>
            <Link to={`${ROUTES.DASHBOARD_NCR}/${ROUTES.ASSETS}`}>Assets</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>Asset: {singleAsset?.id}</Breadcrumb.Item>
        </Breadcrumb>
      </Col> */}
      <Col span={24}>
        <div className="asset-cta-toolbar">
          <div className="asset-action-buttons">
            <div className="asset-actions">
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
                Delete Asset
              </Button>
            </div>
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

export default SingleAsset;
