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
import { LatLngTuple } from 'leaflet';
import { Link, useNavigate } from 'react-router-dom';

import MoveHistoryTable from './MoveHistoryTable';
import { moveHistory1 } from './SampleMoveHistory';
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
import AssetHistory from '../../AssetHistory/AssetHistory';
import AssetMap from '../../AssetMap/AssetMap';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';
import NCRServicesTable from '../NCRServicesTable/NCRServicesTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const SingleAsset = () => {
  const { singleClient } = useClient();
  const [current, setCurrent] = useState('mail');
  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [tableData, setTableData] = useState<SiteType[]>([]);
  const [mapHistoryData, setMapHistoryData] = useState<samplePinDataObj[]>([]);
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [singleAsset, setSingleAsset] = useState<AssetType>()!;
  const [assetHistory, setAssetHistory] = useState<AssetMoveHistoryType[]>([]);
  const assetID: string = window.location.pathname.split('/').pop()!;
  const customerID: string = window.location.pathname.split('/').slice(-3)[0];
  const [successfulAlert, setSuccessfulAlert] = useState(false);
  const [errorAlert, setErrorAlert] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [moveHistoryData, setMoveHistoryData] = useState<samplePinDataObj[]>();
  const [loadingServices, setLoadingServices] = useState(false);
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const navigate = useNavigate();

  const [deleteMessage, setDeleteMessage] = useState(
    ' Are you sure you want to Delete this contract? This action will remove the selected contract and all associated information from the ledger. If you wish to cancel any Contracts this action cannot be undone!'
  );
  const items: TabsProps['items'] = [
    {
      label: 'Asset Entitlements',
      key: 'asset-services',
      children: <NCRServicesTable tableData={serviceData!} />,
    },
    {
      label: 'Asset Pending Tasks',
      key: 'pending-tasks',
      children: <AssetPendingTasks />,
    },
    {
      label: 'Asset History',
      key: 'asset-history',
      children: <AssetHistory />,
    },
  ];
  const convertGeotagData = (geotagPoint: string | undefined) => {
    const geotagPoint2 = geotagPoint || '0, 0';
    const latLonArray = geotagPoint2.split(', ');
    const latLon: LatLngTuple = [
      Number(latLonArray[0]),
      Number(latLonArray[1]),
    ];
    return latLon;
  };
  const convertAssetDataToPin = (sites: any) => {
    const asset: AssetType = sites!;
    const newAsset: samplePinDataObj[] = [
      {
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
        coords: convertGeotagData(asset.site?.geotag!),
      },
    ];
    setMapData(newAsset);
    return newAsset;
  };

  const convertAssetHistoryDataToPins = (sites: any) => {
    const newAssetsList: samplePinDataObj[] = [];
    const assetsList: AssetType[] = sites!;
    for (let i = 0; i < assetsList?.length; i += 1) {
      newAssetsList.push({
        address: ''.concat(
          assetsList[i].site?.addressLine1!,
          ', ',
          assetsList[i].site?.city!,
          ', ',
          assetsList[i].site?.state!,
          ' ',
          assetsList[i].site?.postalCode!,
          ', ',
          assetsList[i].site?.country!
        ),
        serial: singleAsset?.serialNbr,
        id: singleAsset?.id!,
        coords: convertGeotagData(assetsList[i].site?.geotag!),
        moveDate: assetsList[i].updatedAt!,
      });
    }
    setMapHistoryData(newAssetsList);
    return newAssetsList;
  };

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

  const onChange = (e: any) => {
    setCurrent(e.key);
    console.log('click ', e);
  };
  const fetchSingleAsset = async () => {
    try {
      const response = await AssetsService.getAssetByID(assetID);
      setSingleAsset(response.data);
      convertAssetDataToPin(response.data);
      fetchAssetData(response.data.contract.id);
    } catch (error) {
      console.log(error);
    }
  };

  const fetchSingleAssetHistory = async () => {
    try {
      const response = moveHistory1;
      console.log(response);
      setAssetHistory(response);
      convertAssetHistoryDataToPins(response);
    } catch (error) {
      console.log(error);
    }
  };
  useEffect(() => {
    fetchSingleAsset();
    fetchSingleAssetHistory();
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
      setSuccessfulAlert(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset update submitted for review'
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

  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <>
          {mapData?.length > 0 ? (
            <AssetMap
              // eslint-disable-next-line
              greenData={mapData!}
              blueData={mapHistoryData!}
              height={576}
            />
          ) : (
            <Empty
              image={Empty.PRESENTED_IMAGE_SIMPLE}
              description="No assets found"
            />
          )}
        </>
      ),
    },
    {
      label: 'Table View',
      key: 'asset-services',
      children: (
        <>
          <MoveHistoryTable
            currentTableData={singleAsset!}
            pastTableData={moveHistory1}
          />
        </>
      ),
    },
  ];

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
              className="pending-approval-button"
              icon={<BellFilled />}
              type="primary"
              size="large"
              onClick={() => openActionsRequired()}
            >
              Action Required
            </Button> */}
            <div className="asset-actions">
              <Button
                className="updateAssetButton"
                type="default"
                size="large"
                onClick={() => setOpenUpdateAssetModal(true)}
              >
                Update Asset
              </Button>
              <Button
                className="updateAssetButton"
                type="default"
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
      {/* <Col span={16}>
        <Card title="Move History">
          <Tabs
            defaultActiveKey="1"
            className="light-tabs"
            items={moveHistoryItems}
            onChange={(e) => onChange}
          />
        </Card>
      </Col> */}
      <Col span={20}>
        <Tabs
          defaultActiveKey="1"
          className=""
          items={items}
          onChange={(e) => onChange(e)}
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
