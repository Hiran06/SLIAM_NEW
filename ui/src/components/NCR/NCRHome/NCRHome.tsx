import React, { useState, useEffect } from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation } from 'react-router-dom';

import { AssetType } from '../../../models/AssetType';
import AssetsService from '../../../services/AssetsService';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRClientTable from '../NCRClientTable/NCRClientTable';

import './NCRHome.scss';

const data = ['Break Fixes', 'Software Update', 'Part Replacement'];
const customers = ['Customer 1', 'Customer 2', 'Customer 3'];

const NCRHome = () => {
  const location = useLocation();
  const [tableData, setTableData] = useState<AssetType[]>();

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets();
      setTableData(response.data);
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <>
      <Row gutter={16}>
        <Col span={24}>
          <h1 className="page-title">Welcome Michael</h1>
        </Col>
      </Row>
      <Row gutter={16}>
        <Col span={8}>
          <Card title="Assets Pending Approval">
            <p className="status-title">3</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Changes">
            <p className="status-title">1</p>
          </Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Active">
            <p className="status-title">10</p>
          </Card>
        </Col>
      </Row>
      <br />
      <Row gutter={16}>
        <Col span={24}>
          <NCRClientTable />
        </Col>
      </Row>
      <br />
      <Row gutter={16}>
        <Col span={24}>
          <NCRAssetTable tableData={tableData!} />
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
