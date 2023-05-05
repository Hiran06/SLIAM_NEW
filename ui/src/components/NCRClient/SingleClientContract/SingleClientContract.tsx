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

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const SingleClientContract = () => {
  const [singleContract, setSingleContract] = useState<ContractType>()!;
  const contractID: string = window.location.pathname.split('/').pop()!;

  const [loadingAssets, setLoadingAssets] = useState(false);
  const [assetData, setAssetData] = useState<AssetType[]>([]);
  const [assetMismatchData, setAssetMismatchData] = useState<AssetType[]>([]);
  const [assetVerifiedData, setAssetVerifiedData] = useState<AssetType[]>([]);
  const [serviceData, setServiceData] = useState<ServiceType[]>([]);
  const [contractService, setContractService] = useState<ServiceType>();
  const [current, setCurrent] = useState('');
  const axiosPrivate = useAxiosPrivate();
  const [api, contextHolder] = notification.useNotification();
  const navigate = useNavigate();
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
        url: `/assets?contractId=${contractID}`,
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
      axiosPrivate({
        method: 'GET',
        url: `contracts/${contractID}`,
      }).then((response) => {
        setServiceData(response.data.services);
        setSingleContract(response.data);
        setLoadingAssets(false);
      });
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
      axiosPrivate({
        method: 'PUT',
        url: `contracts`,
        params: {
          id: contractID,
          service: contractService!,
        },
      }).then((response) => {
        return response;
      });
    } catch (error) {
      console.log(error);
    }
  };
  const viewSingleCustomer = (customer: string, contract: string) => {
    sessionStorage.setItem('customer', customer);
    navigate(`/ncr/customers/${customer}/contracts/${contract}`);
  };

  return (
    <Row
      gutter={20}
      className="h-full"
      style={{ display: 'flex', flexWrap: 'wrap' }}
    >
      <Col xs={24} xl={4}>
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
            <li className="view-customer">
              <p>
                <span>Customer: </span>
                <Button
                  type="primary"
                  size="small"
                  onClick={() =>
                    viewSingleCustomer(
                      singleContract?.customer?.id!,
                      singleContract?.id!
                    )
                  }
                >
                  View Customer
                </Button>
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
      <Col xs={24} xl={20}>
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
