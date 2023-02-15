import React from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../Routes/Routes';
import AssetTable from '../../AssetTable/AssetTable';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';

import './NCRHome.scss';

const data = ['Break Fixes', 'Software Update', 'Part Replacement'];
const customers = ['Customer 1', 'Customer 2', 'Customer 3'];

const NCRHome = () => {
  const location = useLocation();

  return (
    <>
      <Row gutter={16}>
        <Col span={24}>
          <h1 className="page-title">Welcome Username</h1>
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
          <NCRAssetTable />
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
