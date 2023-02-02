import React from 'react';

import { Col, Row } from 'antd';

import AssetMap from '../../AssetMap/AssetMap';

const NCRClientHome = () => {
  return (
    <>
      <Row>
        <Col span={24}>
          <h1 style={{ fontSize: 'xx-large', color: '#5a5a5a' }}>
            <b>Welcome, David</b>
          </h1>
        </Col>
      </Row>
      <Row>
        <Col span={12}>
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
        </Col>
        <Col span={12}>
          <div>
            <AssetMap />
          </div>
        </Col>
      </Row>
    </>
  );
};

export default NCRClientHome;
