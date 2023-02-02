import React from 'react';

import { Col, Divider, Row } from 'antd';

const NCRClientHome = () => {
  // fetch customer data from api
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer')
      .then((response) => response.json())
      .then((data) => console.log(data));
  };

  return (
    <Row gutter={16}>
      <Col className="gutter-row" span={8}>
        <div>col-6</div>
      </Col>
      <Col className="gutter-row" span={6}>
        <div>col-6</div>
      </Col>
    </Row>
  );
};

export default NCRClientHome;
