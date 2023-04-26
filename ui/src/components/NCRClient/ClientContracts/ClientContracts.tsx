import React, { useState } from 'react';

import { Col, Row } from 'antd';

import { ContractType } from '../../../models/ContractType';
import NCRContractsTable from '../../NCR/NCRContractsTable/NCRContractsTable';

const ClientContracts: React.FC = () => {
  const [data, setData] = useState<ContractType[]>();

  return (
    <Row gutter={16}>
      <Col span={24}>
        <NCRContractsTable
          tableData={data!}
          isCustomer
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'contractNbr', value: 'Contract Number' },
          ]}
        />
      </Col>
    </Row>
  );
};

export default ClientContracts;
