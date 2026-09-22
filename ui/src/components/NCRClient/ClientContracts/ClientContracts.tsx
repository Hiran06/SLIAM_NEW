import React from 'react';

import { Col, Row } from 'antd';

import ClientContractsTable from './ClientContractsTable';

const ClientContracts: React.FC = () => {
  return <ClientContractsTable isCustomer />;
};

export default ClientContracts;
