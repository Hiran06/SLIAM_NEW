import React from 'react';

import { Card, Col, Divider, Row } from 'antd';

import AssetMap from '../../AssetMap/AssetMap';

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
              <Card>
                <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
                  <b>Services</b>
                </h1>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b>20 </b>
                  </span>
                  {}
                  Break Fixes
                </p>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b>18 </b>
                  </span>
                  {}
                  Software Update
                </p>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b>44 </b>
                  </span>
                  {}
                  Parts Replacement
                </p>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b> 39 </b>
                  </span>
                  {}
                  Service A
                </p>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b>30 </b>
                  </span>
                  {}
                  Service B
                </p>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b>60 </b>
                  </span>
                  {}
                  Service C
                </p>
                <p
                  style={{
                    fontSize: 'xx-large',
                    color: '#5a5a5a',
                    marginBottom: '1px',
                  }}
                >
                  <span style={{ color: '#000000' }}>
                    <b>50 </b>
                  </span>
                  {}
                  Service D
                </p>
              </Card>
            </Col>
            <Col span={16}>
              <Card>
                <AssetMap />
              </Card>
            </Col>
          </Row>
        </Card>
      </Col>
    </Row>
  );
};

export default NCRClientHome;
