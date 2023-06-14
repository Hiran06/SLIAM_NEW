import React from 'react';

import { Col, Row } from 'antd';

import './NCRContracts.scss';

import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';

const ClientContracts: React.FC = () => {
  return (
    <Row gutter={16}>
      <Col span={24}>
        <NCRContractsTable
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'contractModifier', value: 'Contract Modifier' },
            { id: 'customerNbr', value: 'Customer Number' },
            { id: 'contractNbr', value: 'Contract Number' },
          ]}
        />
      </Col>
    </Row>
  );
};

export default ClientContracts;
