/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { Row, Col, notification } from 'antd';

import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const NCRCustomers = () => {
  const [api, contextHolder] = notification.useNotification();

  return (
    <Row gutter={16}>
      {contextHolder}
      <Col span={24}>
        <NCRClientTable
          searchFields={[
            { id: 'customerName', value: 'Customer Name' },
            { id: 'customerNbr', value: 'Customer Number' },
          ]}
        />
      </Col>
    </Row>
  );
};

export default NCRCustomers;
