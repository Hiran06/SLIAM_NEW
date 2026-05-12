import { useState } from 'react';

import { Button, Space } from 'antd';
import { useNavigate } from 'react-router-dom';

import './NCRClientHome.scss';

import { UserRole } from '../../../auth/AuthProvider';
import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import Loader from '../../Loader/Loader';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';

const assetActions = [
  {
    title: 'Auto Updates',
    filter: 'autoUpdated=true',
    color: '#096dd9',
  },
  {
    title: 'Auto Moved',
    filter: 'autoMoved=true',
    color: '#389e0d',
  },
  {
    title: 'Action Required',
    filter: 'actionRequired=true',
    color: '#d4b106',
  },
  {
    title: 'Total',
    filter: '',
    color: '#616161',
  },
];

const NCRClientHome = () => {
  const { auth } = useAuth();
  const { singleClient, id } = useClient();
  const [activeAction, setActiveAction] = useState(0);
  const navigate = useNavigate();
  const { location } = window;

  const lastSegment = location.pathname.split('/').pop();

  const getAssetCount = (title: string) => {
    if (title === 'Auto Updates') return singleClient?.autoUpdatedAssetCount;
    if (title === 'Auto Moved') return singleClient?.autoMovedAssetCount;
    if (title === 'Action Required')
      return singleClient?.actionRequiredAssetCount;
    return singleClient?.assetCount || 0;
  };

  const getSingleAssetView = (assetID: string) => {
    if (auth?.roles.includes(UserRole.ncrUser) && lastSegment === 'overview') {
      navigate(`/ncr-user/customers/${id}/assets/${assetID}`);
      return;
    }
    if (lastSegment === 'overview') {
      navigate(`/ncr/customers/${id}/assets/${assetID}`);
    } else {
      navigate(`assets/${assetID}`);
    }
  };

  return (
    <div className="bg-white p-4 rounded-xl">
      <div className="mb-2 customer-overview flex justify-end">
        <Space.Compact>
          {assetActions.map((action, index) => (
            <Button
              key={action.title}
              size="middle"
              className={`flex justify-start align-middle ${
                activeAction === index ? '!border !border-solid' : ''
              } ${index === 0 ? '!rounded-l-md' : ''} ${
                index === assetActions.length - 1 ? '!rounded-r-md' : ''
              } !ml-0`}
              style={
                activeAction === index ? { borderColor: action.color } : {}
              }
              onClick={() => {
                setActiveAction(index);
              }}
            >
              <span className="self-center">{action.title} </span>
              <span
                className="self-center mx-2 text-center"
                style={{ color: action.color }}
              >
                ({getAssetCount(action.title)})
              </span>
            </Button>
          ))}
        </Space.Compact>
      </div>
      <NCRAssetTable
        tableTitle={assetActions[activeAction].title}
        tableAction={getSingleAssetView}
        isCustomer
        tableFilter={assetActions[activeAction].filter}
        customerID={id}
      />
    </div>
  );
};

export default NCRClientHome;
