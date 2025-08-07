import React from 'react';

import { TabsProps, Tabs, Card } from 'antd';
import { useNavigate } from 'react-router-dom';

import NCRAssetList from '../NCRAssetList/NCRAssetList';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import './NCRAssets.scss';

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
    <Card>
      <Tabs
        defaultActiveKey="asset-list"
        items={[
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
        size="small"
        type="line"
        indicator={{ size: (origin) => origin - 20, align: 'center' }}
      />
    </Card>
  );
};

export default NCRAssets;
