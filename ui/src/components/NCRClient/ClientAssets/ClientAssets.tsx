import React from 'react';

import { Row, Col } from 'antd';

import AssetTable from '../../AssetTable/AssetTable';

const NCRClientAssets = () => {
  return (
    <Row gutter={16}>
      <Col span={24}>
        <AssetTable />
      </Col>
    </Row>
  );
};

export default NCRClientAssets;
