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
import { useNavigate, Link, redirect, useLocation } from 'react-router-dom';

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
  const location = useLocation();
  const lastSegment = location.pathname.split('/')[1];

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
    if (lastSegment === 'overview') {
      navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
    } else if (
      location.pathname.includes('ncr') &&
      location.pathname.includes('contracts') &&
      location.pathname.includes('customers')
    ) {
      navigate(`/ncr/assets/${assetID}`);
      navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
    } else if (
      location.pathname.includes('ncr') &&
      location.pathname.includes('contracts')
    ) {
      navigate(`/ncr/assets/${assetID}`);
    } else {
      navigate(`/dashboard/assets/${assetID}`);
    }
  };

  const items: TabsProps['items'] = [
    {
      label: 'Entitlements',
      key: 'services',
      children: <NCRServicesTable tableData={serviceData!} />,
    },
    {
      label: 'Assets',
      key: 'assets',
      children: (
        <NCRAssetTable
          tableData={assetData!}
          tableAction={getSingleAssetView}
          isCustomer
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'contractNbr', value: 'Contract Number' },
            { id: 'serialNbr', value: 'Serial Number' },
            { id: 'productNbr', value: 'Product Number' },
          ]}
        />
      ),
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
          <AssetMap redData={moveHistory} height={576} />
        </Card>
      </Col>
      <Col span={24}>
        <br />
        <Tabs
          defaultActiveKey="1"
          id="singleClientContractTabs"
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
