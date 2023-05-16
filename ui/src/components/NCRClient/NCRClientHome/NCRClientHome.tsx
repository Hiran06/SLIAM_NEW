/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import {
  DollarCircleOutlined,
  RightSquareOutlined,
  BankOutlined,
  FileDoneOutlined,
  AreaChartOutlined,
} from '@ant-design/icons/lib/icons';
import { Card, Tag } from 'antd';
import { useNavigate, useLocation } from 'react-router-dom';

import './NCRClientHome.scss';

import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';

const NCRClientHome = () => {
  const { singleClient } = useClient();
  const [assetLength, setAssetLength] = useState('0');
  const [assetPending, setAssetPending] = useState('0');
  const [assetActions, setAssetActions] = useState('0');
  const [assetsAutoMoved, setAssetsAutoMoved] = useState('0');
  const [sitesGenerated, setSitesGenerated] = useState('0');
  const [tableFilter, setTableFilter] = useState('actionRequired=true');
  const navigate = useNavigate();
  const location = useLocation();
  const [tableTitle, setTableTitle] = useState('Revenue Leakage');
  const lastSegment = location.pathname.split('/').pop();
  const axiosPrivate = useAxiosPrivate();
  const id = sessionStorage.getItem('customer');

  const fetchAssetByStatus = async (status: string) => {
    axiosPrivate({
      method: 'GET',
      url: `assets?customerId=${id}&${status}`,
    })
      .then((response: any) => {
        if (status === 'status=PendingApproval') {
          setAssetPending(response.headers['x-total-count']);
        }
        if (status === 'actionRequired=true') {
          setAssetActions(response.headers['x-total-count']);
        }
      })
      .catch((error: any) => {
        console.log(error);
      });
  };

  useEffect(() => {
    fetchAssetByStatus('status=PendingApproval');
    fetchAssetByStatus('actionRequired=true');
  }, []);

  const getSingleAssetView = (assetID: string) => {
    if (lastSegment === 'overview') {
      navigate(`/ncr/customers/${id}/assets/${assetID}`);
    } else {
      navigate(`assets/${assetID}`);
    }
  };

  const setTableFilterByStatus = (status: { value: string; name: string }) => {
    setTableFilter(status.name);
    setTableTitle(status.value);
  };

  return (
    <>
      <div className="dashboard-tiles">
        <Card
          title="Revenue Leaks"
          className="leaks-card"
          onClick={() =>
            setTableFilterByStatus({
              value: 'Revenue Leakage',
              name: 'actionRequired=true',
            })
          }
          extra={
            <Tag color="volcano" className="revenue-leakage-tag">
              <DollarCircleOutlined />
            </Tag>
          }
        >
          <p className="status-title">{assetActions} </p>
        </Card>

        <Card
          title="Auto Moved Assets"
          className="moved-card"
          onClick={() =>
            setTableFilterByStatus({
              value: 'Auto Moved Assets',
              name: 'status=AutoMoved',
            })
          }
          extra={
            <Tag color="green" className="revenue-leakage-tag">
              <RightSquareOutlined />
            </Tag>
          }
        >
          <p className="status-title">{assetsAutoMoved}</p>
        </Card>

        <Card
          title="Assets Pending Approval"
          onClick={() =>
            setTableFilterByStatus({
              value: 'Assets Pending Approval',
              name: 'status=PendingApproval',
            })
          }
          className="pending-card"
          extra={
            <Tag color="yellow" className="revenue-leakage-tag">
              <FileDoneOutlined />
            </Tag>
          }
        >
          <p className="status-title">{assetPending}</p>
        </Card>

        <Card
          title="Total Assets"
          onClick={() =>
            setTableFilterByStatus({
              value: 'Assets',
              name: 'status=PendingApproval',
            })
          }
          className="total-card"
          extra={
            <Tag color="blue" className="revenue-leakage-tag">
              <AreaChartOutlined />
            </Tag>
          }
        >
          <p className="status-title">{singleClient?.assetCount}</p>
        </Card>
      </div>
      <br />
      <NCRAssetTable
        tableTitle={tableTitle}
        tableAction={getSingleAssetView}
        isCustomer
        tableFilter={tableFilter}
        searchFields={[
          { id: 'actionRequired=true', value: 'Revenue Leakage' },
          { id: 'status', value: 'Status' },
          { id: 'customerNbr', value: 'Customer Number' },
          { id: 'contractNbr', value: 'Contract Number' },
          { id: 'itemInstance', value: 'Item Instance' },
          { id: 'serialNbr', value: 'Serial Number' },
          { id: 'productId', value: 'Product ID' },
        ]}
      />
    </>
  );
};

export default NCRClientHome;
