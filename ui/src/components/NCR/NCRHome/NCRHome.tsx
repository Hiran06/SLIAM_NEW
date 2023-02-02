import React from 'react';

import { Row, Col, Card, List } from 'antd';
import { Link, useLocation } from 'react-router-dom';

import * as ROUTES from '../../../Routes/Routes';

const data = ['Break Fixes', 'Software Update', 'Part Replacement'];
const customers = ['Customer 1', 'Customer 2', 'Customer 3'];

const NCRHome = () => {
  const location = useLocation();

  return (
    <>
      <Row gutter={16}>
        <Col span={24}>
          <h1 className="page-title">Customer Account Name</h1>
        </Col>
      </Row>
      <Row gutter={16}>
        <Col className="gutter-row" span={8}>
          <Card title="Customer" bordered={false}>
            <List
              size="small"
              dataSource={customers}
              renderItem={(item) => (
                <List.Item>
                  <List.Item.Meta
                    title={
                      <Link
                        className={
                          location.pathname === `${ROUTES.CLIENT_PROFILE}`
                            ? 'active'
                            : ''
                        }
                        to={ROUTES.CLIENT_PROFILE}
                      >
                        {item}
                      </Link>
                    }
                  />
                </List.Item>
              )}
            />
          </Card>
        </Col>
        <Col className="gutter-row" span={8}>
          <Card title="Services" bordered={false}>
            <List
              size="small"
              dataSource={data}
              renderItem={(item) => <List.Item>{item}</List.Item>}
            />
          </Card>
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
