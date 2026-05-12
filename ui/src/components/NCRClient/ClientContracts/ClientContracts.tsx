import React from 'react';

import { Col, Row } from 'antd';

import ClientContractsTable from './ClientContractsTable';

const ClientContracts: React.FC = () => {
  return (
    <ClientContractsTable
      isCustomer
      searchFields={[
        { id: 'contractNbr', value: 'Contract Number' },
        { id: 'contractModifier', value: 'Contract Modifier' },
        { id: 'status', value: 'Status' },
        { id: 'customerNbr', value: 'Customer Number' },
      ]}
    />
  );
};

export default ClientContracts;
