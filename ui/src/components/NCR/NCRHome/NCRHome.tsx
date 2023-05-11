import React, { useState, useEffect } from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation, useNavigate } from 'react-router-dom';

import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

import './NCRHome.scss';

const NCRHome = () => {
  const navigate = useNavigate();

  const getSingleAssetView = (assetID: string, customerID: string) => {
    navigate(`/ncr/customers/${customerID}/assets/${assetID}`);
    sessionStorage.setItem('customer', customerID);
  };

  useEffect(() => {
    sessionStorage.setItem('customer', '');
  }, []);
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
            tableTitle="Assets"
            tableFilter="&actionRequired=true"
            tableAction={getSingleAssetView}
            viewCustomer
            isCustomer={false}
            searchFields={[
              { id: 'actionRequired=true', value: 'Revenue Leakage' },
              { id: 'status', value: 'Status' },
              { id: 'customerNbr', value: 'Customer Number' },
              { id: 'contractNbr', value: 'Contract Number' },
              { id: 'itemInstance', value: 'Item Instance' },
              { id: 'serialNbr', value: 'Serial Number' },
              { id: 'productId', value: 'Product ID' },
            ]}
          />
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
