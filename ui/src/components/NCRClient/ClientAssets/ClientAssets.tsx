import React from 'react';

import { Row, Col, Button } from 'antd';

import AssetTable from '../../AssetTable/AssetTable';

const NCRClientAssets = () => {
  return (
    <Row gutter={16}>
      <Col span={24}>
        <Button>Add New Asset</Button>
      </Col>
      <Col span={24}>
        <AssetTable />
      </Col>
    </Row>
  );
};

export default NCRClientAssets;
