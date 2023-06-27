import React from 'react';

import { Card, Tabs, TabsProps } from 'antd';
import { useLocation, useNavigate } from 'react-router-dom';

import ContractAssetsTable from './ContractAssetsTable';
import { useClient } from '../../../Context/ClientContextProvider';
import AssetMap from '../../AssetMap/AssetMap';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';

interface ContractAssetsProps {
  assetData?: any;
  mismatchedData?: any;
  verifiedData?: any;
}

const ContractAssets: React.FC<ContractAssetsProps> = ({
  assetData,
  mismatchedData,
  verifiedData,
}) => {
  const location = useLocation();
  const lastSegment = location.pathname.split('/')[3];
  const navigate = useNavigate();
  const { singleClient } = useClient();
  const getSingleAssetView = (assetID: string) => {
    if (lastSegment === 'overview') {
      navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
    } else if (
      location.pathname.includes('ncr') &&
      location.pathname.includes('contracts') &&
      location.pathname.includes('customers')
    ) {
      navigate(`/ncr/assets/${assetID}`);
      navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
    } else if (
      location.pathname.includes('ncr') &&
      location.pathname.includes('contracts')
    ) {
      navigate(`/ncr/assets/${assetID}`);
    } else {
      navigate(`/dashboard/assets/${assetID}`);
    }
  };

  // const contractAssets: TabsProps['items'] = [
  //   {
  //     label: 'Table View',
  //     key: 'asset-services',
  //     children: (
  //       <>
  //         <ContractAssetsTable
  //           tableData={assetData!}
  //           tableAction={getSingleAssetView}
  //           tableFilter={`contractId=${lastSegment}`}
  //           searchFields={[
  //             { id: 'serviceMismatched=true', value: 'Revenue Leak' },
  //             { id: 'status', value: 'Status' },
  //             { id: 'contractNbr', value: 'Contract Number' },
  //             { id: 'serialNbr', value: 'Serial Number' },
  //             { id: 'productId', value: 'Product ID' },
  //           ]}
  //         />
  //       </>
  //     ),
  //   },
  //   {
  //     label: 'Map View',
  //     key: 'pending-tasks',
  //     children: (
  //       <>
  //         <AssetMap
  //           redData={mismatchedData!}
  //           greenData={verifiedData!}
  //           height={576}
  //         />
  //       </>
  //     ),
  //   },
  // ];

  return (
    <Card title="Assets">
      <ContractAssetsTable
        tableData={assetData!}
        tableAction={getSingleAssetView}
        tableFilter={`contractId=${lastSegment}`}
        searchFields={[
          { id: 'serviceMismatched=true', value: 'Revenue Leak' },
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
