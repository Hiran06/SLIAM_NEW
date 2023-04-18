import React, { useState, useEffect } from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation, useNavigate } from 'react-router-dom';

import AssetsService from '../../../APIServices/AssetsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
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
              { id: 'customerId', value: 'Customer ID' },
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
            searchFields={[
              { id: 'actionRequired=true', value: 'Action Required' },
              { id: 'status', value: 'Status' },
              { id: 'customerId', value: 'Customer ID' },
              { id: 'contractNbr', value: 'Contract Number' },
              { id: 'serialNbr', value: 'Serial Number' },
              { id: 'productNbr', value: 'Product Number' },
            ]}
          />
        </Col>
      </Row>
    </>
  );
};

export default NCRHome;
