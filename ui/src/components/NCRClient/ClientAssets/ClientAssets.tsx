/* eslint-disable react/jsx-props-no-spreading */
import React from 'react';

import { Row, Col } from 'antd';
import { useNavigate } from 'react-router-dom';

import useAuth from '../../../hooks/useAuth';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import ClientAssetTable from '../ClientAssetTable/ClientAssetTable';

const ClientAssets = () => {
  const { auth } = useAuth();
  const navigate = useNavigate();

  const getSingleAssetView = (assetID: string) => {
    navigate(`${assetID}`);
  };

  return (
    <Row gutter={16}>
      {/* eslint-disable-next-line no-restricted-globals */}
      <Col span={24}>
        <>
          {auth.roles.includes('ncr-admin') ||
          auth.roles.includes('ncr-user') ? (
            <NCRAssetTable
              tableAction={getSingleAssetView}
              tableTitle="Assets"
              isCustomer
            />
          ) : (
            <ClientAssetTable
              tableAction={getSingleAssetView}
              tableTitle="Assets"
              isCustomer
            />
          )}
        </>
      </Col>
    </Row>
  );
};

export default ClientAssets;
