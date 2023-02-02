import React from 'react';

import { Card, Col, Divider, Row } from 'antd';

const NCRClientHome = () => {
  // fetch customer data from api
  const fetchCustomerData = () => {
    fetch('http://localhost:3000/api/ncrclient/customer')
      .then((response) => response.json())
      .then((data) => console.log(data));
  };

  return (
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Card title="Services" className="h-full">
          <Row gutter={25}>
            <Col span={8}>
              <Card>List of Services</Card>
            </Col>
            <Col span={16}>
              <Card>Map Component</Card>
            </Col>
          </Row>
        </Card>
      </Col>
    </Row>
  );
};

export default NCRClientHome;
