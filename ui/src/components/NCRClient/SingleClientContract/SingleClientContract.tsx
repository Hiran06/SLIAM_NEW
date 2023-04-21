/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import {
  Breadcrumb,
  Button,
  Card,
  Col,
  DatePicker,
  Drawer,
  Empty,
  Form,
  Input,
  Modal,
  Radio,
  Row,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  notification,
  TablePaginationConfig,
  TabsProps,
} from 'antd';
import { FilterValue } from 'antd/lib/table/interface';
import { LatLngTuple } from 'leaflet';
import './SingleClientContract.scss';
import { useNavigate, Link, redirect, useLocation } from 'react-router-dom';

import ContractsService from '../../../APIServices/ContractsService';
import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import * as ROUTES from '../../../Routes/Routes';
import AssetMap from '../../AssetMap/AssetMap';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import NCRServicesTable from '../../NCR/NCRServicesTable/NCRServicesTable';
import ContractAssets from '../ContractAssets/ContractAssets';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const SingleClientContract = () => {
  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [singleContract, setSingleContract] = useState<ContractType>()!;
  const contractID: string = window.location.pathname.split('/').pop()!;

  const [loadingAssets, setLoadingAssets] = useState(false);
  const [assetData, setAssetData] = useState<AssetType[]>([]);
  const [assetMismatchData, setAssetMismatchData] = useState<AssetType[]>([]);
  const [assetVerifiedData, setAssetVerifiedData] = useState<AssetType[]>([]);
  const [serviceData, setServiceData] = useState<ServiceType[]>([]);
  const [deleteLoading, setDeleteLoading] = useState(false);
  const [openAddService, setOpenAddService] = useState(false);
  const [contractService, setContractService] = useState<ServiceType>();
  const [current, setCurrent] = useState('');
  const axiosPrivate = useAxiosPrivate();
  const [api, contextHolder] = notification.useNotification();
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const [loadingTable, setLoadingTable] = useState(false);
  const onChange = (e: any) => {
    setCurrent(e.key);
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
        <ContractAssets
          assetData={assetData!}
          mismatchedData={assetMismatchData}
          verifiedData={assetVerifiedData}
        />
      ),
    },
  ];
  const sortMismatchedData = (data: AssetType[]) => {
    const newMismatch: AssetType[] = [];
    const newVerified: AssetType[] = [];
    for (let i = 0; i < data?.length; i += 1) {
      if (data[i]?.site?.siteStatus === 'LocationMismatch') {
        newMismatch.push(data[i]);
      } else {
        newVerified.push(data[i]);
      }
    }
    setAssetMismatchData(newMismatch);
    setAssetVerifiedData(newVerified);
  };

  const fetchAssetTableData = async (pageParams: any, filters?: any) => {
    setLoadingTable(true);
    try {
      axiosPrivate({
        method: 'GET',
        url: '/assets',
        params: {
          filters,
          page: pageParams!.current - 1,
          size: pageParams?.pageSize,
        },
      }).then((response) => {
        setAssetData(response.data);
        sortMismatchedData(response.data);
        setTableParams({
          pagination: {
            current: pageParams!.current - 1,
            pageSize: pageParams?.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      console.log(error);
    }
  };

  const fetchContractData = async () => {
    setLoadingAssets(true);
    try {
      const response = await ContractsService.getContractByID(contractID);
      setServiceData(response.data.services);
      setSingleContract(response.data);
      setLoadingAssets(false);
    } catch (error) {
      setLoadingAssets(false);
      console.log(error);
    }
  };

  useEffect(() => {
    fetchContractData();
    fetchAssetTableData(tableParams.pagination);
  }, []);

  const convertDate = (date: any) => {
    const datetime = new Date(date);
    return datetime.toLocaleDateString();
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
      {/* <Col span={24}>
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
      </Col> */}
      <Col span={4}>
        <Card id="ContractProps">
          <h1 style={{ fontSize: 'x-large', color: '#5a5a5a' }}>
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
      <Col span={20}>
        <Tabs
          defaultActiveKey="1"
          id="singleClientContractTabs"
          className="custom-tabs"
          items={items}
          onChange={(e) => onChange}
        />
        <br />
      </Col>
    </Row>
  );
};

export default SingleClientContract;
