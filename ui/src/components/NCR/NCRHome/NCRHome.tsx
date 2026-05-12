import React, { useEffect, useReducer } from 'react';

import { Row, Col, Tabs, TabsProps } from 'antd';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

import './NCRHome.scss';
import { GenericTabs } from '../../comman/GenericTabs';

const NCRHome = () => {
  const { pageSize } = useUserPreferences();
  const navigate = useNavigate();
  const { setId } = useClient();

  const getSingleAssetView = (assetID: string, customerID: string) => {
    setId(customerID);
    navigate(`/ncr/customers/${customerID}/assets/${assetID}`);
  };

  return (
    <div>
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Home</h1>
        {/* <p>Explore customers and auto updated assets at a glance.</p> */}
      </div>
      <GenericTabs
        tabs={[
          {
            key: 'customers',
            label: 'Customers',
            children: (
              <NCRClientTable
                searchFields={[
                  { id: 'customerName', value: 'Customer Name' },
                  { id: 'customerNbr', value: 'Customer Number' },
                ]}
              />
            ),
          },
          {
            key: 'assets',
            label: 'Latest Updates',
            children: (
              <NCRAssetTable
                tableTitle="Latest Updates"
                tableFilter="autoUpdated=true"
                tableAction={getSingleAssetView}
                viewCustomer
              />
            ),
          },
        ]}
        defaultActiveKey="customers"
      />
    </div>
  );
};

export default NCRHome;
