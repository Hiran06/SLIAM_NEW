/* eslint-disable react-hooks/exhaustive-deps */
import React, { useEffect, useState } from 'react';

import {
  Breadcrumb,
  Button,
  Card,
  Col,
  DatePicker,
  Drawer,
  Form,
  Input,
  Modal,
  Radio,
  Row,
  Select,
  Space,
  Table,
  Tabs,
  TabsProps,
  Tag,
  notification,
} from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { LatLngTuple } from 'leaflet';
import './SingleClientContract.scss';
import { useNavigate, Link, redirect } from 'react-router-dom';

import { contract1AssetLocations } from './SampleContracts/SampleContractData';
import AssetsService from '../../../APIServices/AssetsService';
import ContractsService from '../../../APIServices/ContractsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import { ServiceType } from '../../../models/ServiceType';
import * as ROUTES from '../../../Routes/Routes';
import AssetMap from '../../AssetMap/AssetMap';
import { sampleBreakFixData } from '../../AssetMap/SampleData';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import NCRServicesTable from '../../NCR/NCRServicesTable/NCRServicesTable';
import { contract1AssetLocations1 } from '../../SingleContract/SampleContracts/SampleContractData';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const SingleClientContract = () => {
  const moveHistory = contract1AssetLocations1;
  const { singleClient } = useClient();
  const [mapData, setMapData] = useState<LatLngTuple[]>(sampleBreakFixData);
  const [singleContract, setSingleContract] = useState<ContractType>()!;
  const contractID: string = window.location.pathname.split('/').pop()!;
  const [openDeleteContractModal, setOpenDeleteContractModal] = useState(false);
  const [openUpdateContractModal, setOpenUpdateContractModal] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loadingAssets, setLoadingAssets] = useState(false);
  const [assetData, setAssetData] = useState<AssetType[]>();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [deleteLoading, setDeleteLoading] = useState(false);
  const [openAddService, setOpenAddService] = useState(false);
  const [contractService, setContractService] = useState<ServiceType>();
  const [loading, setLoading] = useState(false);
  const [current, setCurrent] = useState('');

  const [deleteMessage, setDeleteMessage] = useState(
    ' Are you sure you want to Delete this contract? This action will remove the selected contract and all associated information from the ledger. If you wish to cancel any Contracts this action cannot be undone!'
  );
  const [api, contextHolder] = notification.useNotification();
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
  const onChange = (e: any) => {
    setCurrent(e.key);
  };

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
  };
  const columns: ColumnsType<AssetType> = [
    // {
    //   title: 'Item Instance',
    //   dataIndex: 'itemInstance',
    //   key: 'itemInstance',
    //   render: (text) => <p>{text}</p>,
    // },
    {
      title: 'Product ID',
      dataIndex: 'productId',
      key: 'productId',
    },
    {
      title: 'Manufacturer',
      dataIndex: 'manufacturer',
      key: 'manufacturer',
    },

    {
      title: 'Serial Number',
      dataIndex: 'serialNbr',
      key: 'serialNbr',
    },
    // {
    //   title: 'Software Key Id',
    //   dataIndex: 'softwareKeyId',
    //   key: 'softwareKeyId',
    // },
    {
      title: 'Owner',
      dataIndex: 'owner',
      key: 'owner',
    },
    // {
    //   title: 'Geotag',
    //   dataIndex: 'geotag',
    //   key: 'geotag',
    // },

    {
      title: 'Contract',
      dataIndex: 'contract',
      key: 'contract',
      render: (text, { contract, id }) => <span>{contract?.contractNbr}</span>,
    },

    {
      title: 'Created At',
      dataIndex: 'createdAt',
      key: 'createdAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Pending') {
          color = 'blue';
        }
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Is Retired',
      dataIndex: 'retired',
      key: 'retired',
      render: (text, { retired, id }) => {
        let color = 'green';
        const retiredText = retired ? 'Retired' : 'Not Retired';
        if (retired === true) {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={id}>
            {retiredText}
          </Tag>
        );
      },
    },
    {
      title: 'Active',
      dataIndex: 'active',
      key: 'active',
      render: (text, { active, id }) => {
        let color = 'green';
        const activeText = active ? 'Active' : 'Inactive';
        if (active === false) {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={id}>
            {activeText}
          </Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Space size="middle">
          <Button
            type="primary"
            size="small"
            onClick={() => getSingleAssetView(record.id!)}
          >
            View
          </Button>
        </Space>
        // <Link to={`/ncr/customers/${singleClient?.id}/assets/${record.id}`}>
        //   VIEW
        // </Link>
      ),
    },
  ];

  const items: TabsProps['items'] = [
    // {
    //   label: 'Asset Pending Tasks',
    //   key: 'pending-tasks',
    //   children: <AssetPendingTasks />,
    // },
    {
      label: 'Entitlements',
      key: 'services',
      children: <NCRServicesTable tableData={serviceData!} />,
    },
    {
      label: 'Assets',
      key: 'assets',
      children: <NCRAssetTable tableData={assetData!} columnParams={columns} />,
    },
  ];

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssetsByContractID(contractID);
      setAssetData(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  const fetchContractData = async () => {
    setLoadingAssets(true);
    try {
      await ContractsService.getContractByID(contractID)
        .then((response: { data: any }) => {
          setSuccessfulAssetCreation(true);
          setErrorAssetCreation(false);
          setSingleContract(response.data);
          fetchAssetTableData();
        })
        .then(async () => {
          const contractNbr = singleContract?.contractNbr;
          await ContractsService.getAllActiveContractServices(contractID!).then(
            (response) => {
              if (response.data.length >= 0) {
                setSuccessfulAssetCreation(true);
                setErrorAssetCreation(false);
                setServiceData(response.data);
                setLoadingAssets(false);
              } else {
                setSuccessfulAssetCreation(false);
                setErrorAssetCreation(true);
                setLoadingAssets(false);
              }
            }
          );
        })
        // .then(async () => {
        //   await AssetsService.getAssetsByContractID(contractID!).then(
        //     (response) => {
        //       if (response.data.length >= 0) {
        //         setSuccessfulAssetCreation(true);
        //         setErrorAssetCreation(false);
        //         setAssetData(response.data);
        //         setLoadingAssets(false);
        //       } else {
        //         setSuccessfulAssetCreation(false);
        //         setErrorAssetCreation(true);
        //         setLoadingAssets(false);
        //       }
        //     }
        //   );
        // })
        .catch((error: any) => {
          console.log(error);
        });
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchContractData();
  }, []);

  const deleteContract = async () => {
    setDeleteLoading(true);
    try {
      const response = await ContractsService.deleteContract(contractID);
      console.log(response);
      setDeleteLoading(false);
      setTimeout(() => {
        navigate(`/ncr/customers/${singleClient?.id}/contracts/`);
        setDeleteLoading(false);
      }, 3000);
      openNotificationWithIcon(
        'success',
        'Success',
        'Contract deletion successful'
      );
    } catch (error) {
      setDeleteLoading(false);
      openNotificationWithIcon('error', 'Error', 'Delete contract failed');
      console.log(error);
    }
  };

  const convertDate = (date: any) => {
    const datetime = new Date(date);
    return datetime.toLocaleDateString();
  };

  const updateContract = async () => {
    try {
      const response = await ContractsService.updateContract(
        contractID,
        singleContract!
      );

      openNotificationWithIcon(
        'success',
        'Success',
        'Contract update successfully'
      );
      setLoading(false);
      return response;
    } catch (error) {
      openNotificationWithIcon('error', 'Failed', 'Contract update failed');
      setLoading(false);
    }
  };

  const addService = async () => {
    try {
      const response = await ContractsService.createContractService(
        contractID,
        contractService!
      );
      return response;
    } catch (error) {
      console.log(error);
    }
  };

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Breadcrumb style={{ margin: '16px 0' }}>
          <Breadcrumb.Item>
            <Link to={ROUTES.DASHBOARD_NCR_CLIENT}>Home</Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>
            <Link
              to={`${ROUTES.DASHBOARD_NCR_CLIENT}/${ROUTES.CLIENT_CONTRACTS}`}
            >
              Contracts
            </Link>
          </Breadcrumb.Item>
          <Breadcrumb.Item>Contract: {singleContract?.id}</Breadcrumb.Item>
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
              onClick={() => setOpenUpdateContractModal(true)}
            >
              Update Contract
            </Button>
            <Button
              className="updateAssetButton"
              type="primary"
              size="large"
              onClick={() => setOpenAddService(true)}
            >
              Add Service
            </Button>
            <Button
              className="updateAssetButton"
              type="primary"
              size="large"
              onClick={() => setOpenDeleteContractModal(true)}
            >
              Delete Contract
            </Button>
          </div>
        </div>
      </Col>
      <Col span={8}>
        <Card id="ContractProps">
          <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
            <b>Contract Information</b>
          </h1>
          <ul className="AssetPropsList">
            <li>
              <p>
                <span>Quote ID:</span> {singleContract?.id}{' '}
              </p>
            </li>
            <li>
              <p>
                <span>Contract Number:</span> {singleContract?.contractNbr}
              </p>
            </li>
            <li>
              <p>
                <span>Customer ID:</span> {singleContract?.customer?.id}
              </p>
            </li>
            <li>
              <p>
                <span>Category:</span> {singleContract?.category}
              </p>
            </li>
            <li>
              <p>
                <span>NCR ID: </span>
                {singleContract?.ncrId}
              </p>
            </li>
            <li>
              <p>
                <span>Status:</span> {singleContract?.status}
              </p>
            </li>
            <li>
              <p>
                <span>Start Date:</span> {singleContract?.startDate}
              </p>
            </li>
            <li>
              <p>
                <span>End Date:</span> {singleContract?.endDate}
              </p>
            </li>
            <li>
              <p>
                <span>Created: </span>
                {convertDate(singleContract?.createdAt)}
              </p>
            </li>
            <li>
              <p>
                <span>Updated:</span> {convertDate(singleContract?.updatedAt)}
              </p>
            </li>
            {/* <li>Active: {singleContract?.active}</li> */}
          </ul>
        </Card>
      </Col>
      <Col span={16}>
        <Card>
          <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
            <b>Assets</b>
          </h1>
          <AssetMap greenData={moveHistory} height={576} />
        </Card>
      </Col>
      <Modal
        title="Delete Contract"
        open={openDeleteContractModal}
        onCancel={() => setOpenDeleteContractModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenDeleteContractModal(false)}
          >
            Cancel
          </Button>,
          <Button
            key="submit"
            type="primary"
            size="large"
            danger
            loading={deleteLoading}
            onClick={() => deleteContract()}
          >
            Delete Contract
          </Button>,
        ]}
      >
        {deleteMessage}
      </Modal>{' '}
      <Drawer
        title="Update Contract"
        open={openUpdateContractModal}
        placement="right"
        size="large"
        closable
        onClose={() => setOpenUpdateContractModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenUpdateContractModal(false)}
          >
            Cancel
          </Button>,
          <Button
            style={{ marginLeft: '10px' }}
            key="submit"
            type="primary"
            size="large"
            onClick={() => updateContract()}
          >
            Update Contract
          </Button>,
        ]}
      >
        <Form>
          {contextHolder}
          <br />

          <Form.Item label="Contract Number">
            <Input
              placeholder="Enter Contract Number"
              value={singleContract?.contractNbr}
              onChange={(e) => {
                setSingleContract({
                  ...singleContract!,
                  contractNbr: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Category">
            <Input
              placeholder="Enter Category"
              value={singleContract?.category}
              onChange={(e) => {
                setSingleContract({
                  ...singleContract!,
                  category: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Customer">
            <Input
              placeholder="Enter Customer Number"
              value={singleContract?.customer?.id}
              onChange={(e) => {
                setSingleContract({
                  ...singleContract!,
                  customer: { ...singleContract?.customer, id: e.target.value },
                });
              }}
            />
          </Form.Item>
          <Form.Item label="NCR ID">
            <Input
              placeholder="Enter NCR ID"
              value={singleContract?.ncrId}
              onChange={(e) => {
                setSingleContract({
                  ...singleContract!,
                  ncrId: e.target.value,
                });
              }}
            />
          </Form.Item>

          <Form.Item label="Is the contract active?">
            <Radio.Group
              value={singleContract?.status}
              onChange={(e) =>
                setSingleContract({
                  ...singleContract!,
                  status: e.target.value,
                })
              }
            >
              <Radio value="true">Yes</Radio>
              <Radio value="false">No</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item label="Start Date">
            <DatePicker
              placeholder={singleContract?.startDate}
              onChange={(date, dateString) =>
                setSingleContract({ ...singleContract!, startDate: dateString })
              }
            />
          </Form.Item>
          <Form.Item label="End Date">
            <DatePicker
              placeholder={singleContract?.endDate}
              onChange={(date, dateString) =>
                setSingleContract({ ...singleContract!, endDate: dateString })
              }
            />
          </Form.Item>
          <br />
        </Form>
      </Drawer>
      <Drawer
        title="Add Service"
        open={openAddService}
        placement="right"
        size="large"
        closable
        onClose={() => setOpenAddService(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenAddService(false)}
          >
            Cancel
          </Button>,
          <Button
            style={{ marginLeft: '10px' }}
            key="submit"
            type="primary"
            size="large"
            onClick={() => addService()}
          >
            Add Service
          </Button>,
        ]}
      >
        <Form>
          {contextHolder}
          <br />
          <Form.Item label="Service Number">
            <Input
              placeholder="Enter Service Number"
              value={contractService?.serviceNbr}
              onChange={(e) => {
                setContractService({
                  ...contractService!,
                  serviceNbr: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Service Category">
            <Input
              placeholder="Enter Service Category"
              value={contractService?.serviceCategory}
              onChange={(e) =>
                setContractService({
                  ...contractService!,
                  serviceCategory: e.target.value,
                })
              }
            />
          </Form.Item>
          <Form.Item label="Service Description">
            <Input
              placeholder="Enter Service Description"
              value={contractService?.serviceDesc}
              onChange={(e) =>
                setContractService({
                  ...contractService!,
                  serviceDesc: e.target.value,
                })
              }
            />
          </Form.Item>
        </Form>
      </Drawer>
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
    </Row>
  );
};

export default SingleClientContract;
