import React, { useState, useEffect } from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation } from 'react-router-dom';

import AssetsService from '../../../APIServices/AssetsService';
import { AssetType } from '../../../models/AssetType';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

import './NCRHome.scss';

const data = ['Break Fixes', 'Software Update', 'Part Replacement'];
const customers = ['Customer 1', 'Customer 2', 'Customer 3'];

const NCRHome = () => {
  const location = useLocation();
  const [tableData, setTableData] = useState<AssetType[]>();
  const [assetLength, setAssetLength] = useState(0);
  const [assetPending, setAssetPending] = useState(0);
  const [assetChanges, setAssetChanges] = useState(0);

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets();
      setAssetLength(response.data.length);
      setTableData(response.data);
    } catch (error: any) {
      setTableData([]);
      console.log(error);
    }
  };

  const fetchAssetByStatus = async (status: string) => {
    try {
      const response = await AssetsService.getAssetsByStatus(status);
      if (status === 'Pending') {
        setAssetPending(response.data.length);
      }
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    // fetchAssetByStatus('Pending');
    // fetchAssetByStatus('Changes');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return (
    <>
      <Row gutter={16}>
        <Col span={24}>
          <NCRClientTable />
        </Col>
      </Row>
      <br />
      <Row gutter={16}>
        <Col span={24}>
          <NCRAssetTable tableData={tableData!} tableTitle="Asset Updates" />
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
