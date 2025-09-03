import React, { useEffect, useReducer } from 'react';

import { Row, Col } from 'antd';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

import './NCRHome.scss';

const NCRHome = () => {
  const { pageSize } = useUserPreferences();
  const navigate = useNavigate();
  const { setId } = useClient();

  const getSingleAssetView = (assetID: string, customerID: string) => {
    setId(customerID);
    navigate(`/ncr/customers/${customerID}/assets/${assetID}`);
  };

  return (
    <>
      <Row gutter={16}>
        <Col span={24}>
          <NCRClientTable
            searchFields={[
              { id: 'customerName', value: 'Customer Name' },
              { id: 'customerNbr', value: 'Customer Number' },
            ]}
          />
        </Col>
      </Row>
      <br />
      <Row gutter={16} id="ncr-home-assets">
        <Col span={24}>
          <NCRAssetTable
            tableTitle="Latest Updates"
            tableFilter="autoUpdated=true"
            tableAction={getSingleAssetView}
            viewCustomer
          />
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
