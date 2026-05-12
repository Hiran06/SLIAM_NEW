/* eslint-disable react/jsx-props-no-spreading */

import { Row, Col } from 'antd';
import { useNavigate } from 'react-router-dom';

import useAuth from '../../../hooks/useAuth';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';
import { useClient } from '../../../Context/ClientContextProvider';

const ClientAssets = () => {
  const { id } = useClient();
  const { auth } = useAuth();
  const navigate = useNavigate();

  const getSingleAssetView = (assetID: string) => {
    navigate(`${assetID}`);
  };

  return (
    <div className="bg-white p-4 rounded-xl">
      {(auth.roles.includes('ncr-admin') ||
        auth.roles.includes('ncr-user')) && (
        <NCRAssetTable
          tableAction={getSingleAssetView}
          tableTitle="Assets"
          isCustomer
          customerID={id}
        />
      )}
    </div>
  );
};

export default ClientAssets;
