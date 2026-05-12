import React from 'react';

import { Col, Row } from 'antd';

import './NCRContracts.scss';

import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';

const NCRContracts: React.FC = () => {
  return (
    <>
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Contracts</h1>
        {/* <p>Explore customers and auto updated assets at a glance.</p> */}
      </div>
      <NCRContractsTable
        searchFields={[
          { id: 'contractModifier', value: 'Contract Modifier' },
          { id: 'status', value: 'Status' },
          { id: 'customerNbr', value: 'Customer Number' },
        ]}
      />
    </>
  );
};

export default NCRContracts;
