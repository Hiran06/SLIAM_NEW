/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { Button, Card, Col, Divider, Empty, Row, Space, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { LatLngTuple } from 'leaflet';
import { useNavigate, useLocation } from 'react-router-dom';

import './NCRClientHome.scss';

import AssetsService from '../../../APIServices/AssetsService';
import CustomerService from '../../../APIServices/CustomerService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import { CustomerType } from '../../../models/CustomerType';
import { samplePinDataObj } from '../../../models/PinDataType';
import AssetMap from '../../AssetMap/AssetMap';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import ClientAssets from '../ClientAssets/ClientAssets';

const NCRClientHome = () => {
  const { singleClient } = useClient();
  const [assetLength, setAssetLength] = useState('0');
  const [assetPending, setAssetPending] = useState('0');
  const [assetChanges, setAssetChanges] = useState('0');
  const [customerDetails, setCustomerDetails] = useState<CustomerType>();
  const navigate = useNavigate();
  const location = useLocation();
  const lastSegment = location.pathname.split('/').pop();

  const [tableData, setTableData] = useState<AssetType[]>();

  const fetchAssetByStatus = async (status: string) => {
    try {
      // /assets?status=PendingApproval&page=0&size=5
      const response = await AssetsService.getAssets(
        `&customerId=${singleClient?.id}&actionRequired=true`
      );
      if (status === 'PendingApproval') {
        setAssetPending(response.headers['x-total-count']);
      }
      setTableData(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  const getCustomerDetails = async () => {
    try {
      const response = await CustomerService.getCustomerByID(singleClient?.id!);
      setCustomerDetails(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets(
        `&customerId=${singleClient?.id}`
      );
      setAssetLength(response.headers['x-total-count']);
      fetchAssetByStatus('PendingApproval');
    } catch (error: any) {
      setTableData([]);
      console.log(error);
    }
  };

  const getSingleAssetView = (assetID: string) => {
    if (lastSegment === 'overview') {
      navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
    } else {
      navigate(`assets/${assetID}`);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    getCustomerDetails();
  }, [singleClient]);

  return (
    <>
      <Row gutter={20}>
        <Col span={8}>
          <Card title="Assets Action Required">
            <p className="status-title">{assetPending}</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Pending Approval">
            <p className="status-title">{assetChanges}</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Active">
            <p className="status-title">{customerDetails?.assetCount}</p>
          </Card>
        </Col>
      </Row>
      <br />
      <NCRAssetTable
        tableData={tableData!}
        tableTitle="Assets Action Required"
        tableAction={getSingleAssetView}
        isCustomer
        searchFields={[
          { id: 'actionRequired=true', value: 'Action Required' },
          { id: 'status', value: 'Status' },
          { id: 'contractNbr', value: 'Contract Number' },
          { id: 'serialNbr', value: 'Serial Number' },
          { id: 'productNbr', value: 'Product Number' },
        ]}
      />
      {/* <Row gutter={20} style={{ marginTop: '20px' }}>
        <Col span={8}>
          <Card>
            <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
              <b>Entitlements</b>
            </h1>
            <ul className="buttonsList">
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Break Fixes
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Software Update
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Parts Replacement
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service A
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service B
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service C
                </Button>
              </li>
              <li>
                <Button
                  className="service-btn"
                  type="text"
                  onClick={() => {
                    getPendingAssetData(tableData);
                  }}
                >
                  <b>
                    {}
                    {tableData?.length! > 0
                      ? tableData?.length.toString().concat(' ')
                      : '0 '}
                    {}
                  </b>
                  Service D
                </Button>
              </li>
            </ul>
          </Card>
        </Col>
        <Col span={16}>
          <Card>
            <AssetMap yellowData={tableData!} height={576} />
          </Card>
        </Col>
      </Row> */}
    </>
  );
};

export default NCRClientHome;
