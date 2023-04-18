import React, { useState, useEffect } from 'react';

import { Row, Col, Card, List, Tooltip } from 'antd';
import { Link, useLocation, useNavigate } from 'react-router-dom';

import AssetsService from '../../../APIServices/AssetsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

import './NCRHome.scss';

const data = ['Break Fixes', 'Software Update', 'Part Replacement'];
const customers = ['Customer 1', 'Customer 2', 'Customer 3'];

const NCRHome = () => {
  const location = useLocation();
  const [tableData, setTableData] = useState<AssetType[]>();
  const navigate = useNavigate();
  const { singleClient } = useClient();

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets(`&actionRequired=true&`);
      setTableData(response.data);
    } catch (error: any) {
      setTableData([]);
      console.log(error);
    }
  };

  const getSingleAssetView = (assetID: string, customerID: string) => {
    navigate(`/ncr/customers/${customerID}/assets/${assetID}`);
    sessionStorage.setItem('customer', customerID);
  };

  useEffect(() => {
    fetchAssetTableData();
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
            tableData={tableData!}
            tableTitle="Assets"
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
