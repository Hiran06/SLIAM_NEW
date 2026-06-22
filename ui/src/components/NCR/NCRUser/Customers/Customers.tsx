import { Row, Col } from 'antd';

import NCRUserCustomerTable from './CustomersTable';

const NCRUserCustomers = () => {
  return (
    <Row gutter={16}>
      <Col span={24}>
        <NCRUserCustomerTable />
      </Col>
    </Row>
  );
};

export default NCRUserCustomers;
