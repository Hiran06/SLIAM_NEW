/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { Button, Card, Col, Divider, Empty, Row, Space, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { LatLngTuple } from 'leaflet';
import { useNavigate, useLocation } from 'react-router-dom';

import './NCRClientHome.scss';

import CustomerService from '../../../APIServices/CustomerService';
import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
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
  const [assetActions, setAssetActions] = useState('0');
  const [customerDetails, setCustomerDetails] = useState<CustomerType>();
  const navigate = useNavigate();
  const location = useLocation();
  const lastSegment = location.pathname.split('/').pop();
  const client = sessionStorage.getItem('customer');
  const axiosPrivate = useAxiosPrivate();
  const fetchAssetByStatus = async (status: string) => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `customerId=${client}&${status}`,
      }).then((response: any) => {
        if (status === 'PendingApproval') {
          setAssetPending(response.headers['x-total-count']);
        }
        if (status === 'ActionRequired=true') {
          setAssetActions(response.headers['x-total-count']);
        }
      });
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetByStatus('status=PendingApproval');
    fetchAssetByStatus('ActionRequired=true');
  }, []);

  const getCustomerDetails = async (customer: string) => {
    try {
      const response = await CustomerService.getCustomerByID(customer!);
      setCustomerDetails(response.data);
    } catch (error: any) {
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
    getCustomerDetails(singleClient?.id!);
    // fetchAssetTableData();
  }, [singleClient]);

  return (
    <>
      <Row gutter={20}>
        <Col span={8}>
          <Card title="Assets Action Required">
            <p className="status-title">{assetActions}</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Pending Approval">
            <p className="status-title">{assetPending}</p>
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
        tableTitle="Assets"
        tableAction={getSingleAssetView}
        isCustomer
        tableFilter="&actionRequired=true"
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
