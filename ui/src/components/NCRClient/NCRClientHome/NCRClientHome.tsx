import React from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../Routes/Routes';
import AssetMap from '../../AssetMap/AssetMap';
import AssetTable from '../../AssetTable/AssetTable';

const data = ['Break Fixes', 'Software Update', 'Part Replacement'];
const customers = ['Customer 1', 'Customer 2', 'Customer 3'];

const NCRClientHome = () => {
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
          <Card title="Assets Pending Approval">3</Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Changes">1</Card>
        </Col>
        <Col span={8}>
          <Card title="Assets Active">55</Card>
        </Col>
      </Row>
      <br />
      <Row gutter={16}>
        <Col span={24}>
          <AssetTable />
          <AssetMap />
        </Col>
      </Row>
    </>
  );
};

export default NCRClientHome;
