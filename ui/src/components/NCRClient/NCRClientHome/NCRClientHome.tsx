/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { Button, Card, Col, Divider, Empty, Row, Space, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { LatLngTuple } from 'leaflet';
import { useNavigate, useLocation } from 'react-router-dom';

import './NCRClientHome.scss';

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
  const [assetsAutoMoved, setAssetsAutoMoved] = useState('0');
  const [sitesGenerated, setSitesGenerated] = useState('0');
  const navigate = useNavigate();
  const location = useLocation();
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

  return (
    <>
      <div className="dashboard-tiles">
        <Card title="Asset Revenue Leaks">
          <p className="status-title">{assetActions}</p>
        </Card>

        <Card title="Assets Auto Moved">
          <p className="status-title">{assetsAutoMoved}</p>
        </Card>

        <Card title="Sites Generated">
          <p className="status-title">{sitesGenerated}</p>
        </Card>
        <Card title="Assets Pending Approval">
          <p className="status-title">{assetPending}</p>
        </Card>

        <Card title="Total Assets">
          <p className="status-title">{singleClient?.assetCount}</p>
        </Card>
      </div>
      <br />
      <NCRAssetTable
        tableTitle="Assets"
        tableAction={getSingleAssetView}
        isCustomer
        tableFilter="&actionRequired=true"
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
