import React from 'react';

import { Card } from 'antd';

import ContractAssetsTable from './ContractAssetsTable';

interface ContractAssetsProps {
  assetData?: any;
  isCustomer?: boolean;
}

const ContractAssets: React.FC<ContractAssetsProps> = ({
  assetData,
  isCustomer,
}) => {
  const { location } = window;
  const lastSegment = location.pathname.split('/')[3];

  return (
    <Card title="Assets">
      <ContractAssetsTable
        tableData={assetData}
        tableFilter={`contractId=${lastSegment}`}
        isCustomer={isCustomer}
        searchFields={[
          { id: 'status', value: 'Status' },
          { id: 'contractNbr', value: 'Contract Number' },
          { id: 'serialNbr', value: 'Serial Number' },
          { id: 'productId', value: 'Product ID' },
        ]}
      />

      <br />
    </Card>
  );
};

export default ContractAssets;
