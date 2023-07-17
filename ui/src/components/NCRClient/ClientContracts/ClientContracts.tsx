import React, { useState } from 'react';

import { Col, Row } from 'antd';

import ClientContractsTable from './ClientContractsTable';
import { ContractType } from '../../../models/ContractType';

const ClientContracts: React.FC = () => {
  return (
    <Row gutter={16}>
      <Col span={24}>
        <ClientContractsTable
          isCustomer
          searchFields={[
            { id: 'contractNbr', value: 'Contract Number' },
            { id: 'contractModifier', value: 'Contract Modifier' },
            { id: 'status', value: 'Status' },
            { id: 'customerNbr', value: 'Customer Number' },
          ]}
        />
      </Col>
    </Row>
  );
};

export default ClientContracts;
