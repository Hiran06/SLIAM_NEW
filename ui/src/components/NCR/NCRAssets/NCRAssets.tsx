import React from 'react';

import { TabsProps, Tabs, Card } from 'antd';
import { useNavigate } from 'react-router-dom';

import NCRAssetList from '../NCRAssetList/NCRAssetList';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import './NCRAssets.scss';
import { GenericTabs } from '../../comman/GenericTabs';

const items: TabsProps['items'] = [
  /* {
    key: 'service-tag',
    label: 'Service Tag',
    children: <TabServiceTag />,
  }, */
  /* {
    key: 'site-name',
    label: 'Site Name',
    children: <TabSiteName />,
  }, */
];

const NCRAssets = () => {
  const navigate = useNavigate();

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
  };

  return (
    <div className="w-full">
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Assets</h1>
        {/* <p>Explore customers and auto updated assets at a glance.</p> */}
      </div>
      <GenericTabs
        tabs={[
          {
            key: 'asset-list',
            label: 'Assets',
            children: (
              <NCRAssetTable
                tableAction={getSingleAssetView}
                tableTitle="Assets"
                isCustomer={false}
              />
            ),
          },
          {
            key: 'customer-asset-list',
            label: 'Customer Asset List',
            children: <NCRAssetList />,
          },
        ]}
        defaultActiveKey="asset-list"
      />
    </div>
  );
};

export default NCRAssets;
