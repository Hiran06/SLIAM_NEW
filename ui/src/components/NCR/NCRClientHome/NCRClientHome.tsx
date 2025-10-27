/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
/* eslint-disable no-nested-ternary */
/* eslint-disable no-unsafe-optional-chaining */
import React, { useEffect, useState } from 'react';

import { Button, Space } from 'antd';
import { useNavigate } from 'react-router-dom';

import './NCRClientHome.scss';

import { UserRole } from '../../../auth/AuthProvider';
import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import Loader from '../../Loader/Loader';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';

const NCRClientHome = () => {
  const { auth } = useAuth();
  const { singleClient, id } = useClient();
  const [activeTitle, setActiveTitle] = useState('Auto Updates');
  const [tableFilter, setTableFilter] = useState('autoUpdated=true');
  const navigate = useNavigate();
  const { location } = window;
  const [tableTitle, setTableTitle] = useState('Auto Updates Assets');
  // const [customerData, setCustomerData] = useState<CustomerType>();
  const lastSegment = location.pathname.split('/').pop();

  // const fetchAssetByStatus = async (status: string) => {
  //   axiosPrivate({
  //     method: 'GET',
  //     url: `assets?customerId=${id}&${status}`,
  //   })
  //     .then((response: any) => {
  //       if (status === 'status=PendingApproval') {
  //         setAssetPending(response.headers['x-total-count']);
  //       }
  //     })
  //     .catch((error: any) => {
  //       console.log(error);
  //     });
  // };
  //
  // useEffect(() => {
  //   fetchAssetByStatus('status=PendingApproval');
  // }, []);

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

  const setTableFilterByStatus = (status: { value: string; name: string }) => {
    setTableFilter(status.name);
    setTableTitle(status.value);
  };

  if (!singleClient) {
    return <Loader location="customer-overview" />;
  }

  return (
    <>
      <div className="mt-4 mb-2 customer-overview flex justify-end">
        <Space.Compact>
          <Button
            size="large"
            className={`flex justify-start align-middle !rounded-l-md ${
              activeTitle === 'Auto Updates'
                ? '!border !border-solid !border-[#096dd9]'
                : ''
            }`}
            onClick={() => {
              setTableFilterByStatus({
                value: 'Auto Update Assets',
                name: 'autoUpdated=true',
              });
              setActiveTitle('Auto Updates');
            }}
          >
            <span className="self-center">Auto Updates </span>
            <span className="self-center mx-2 text-ncr-brand-dark-teal px-3 py-1 text-md rounded-md bg-ncr-brand-light-teal text-center">
              {singleClient?.autoUpdatedAssetCount === undefined
                ? 0
                : singleClient?.autoUpdatedAssetCount}
            </span>
          </Button>
          <Button
            size="large"
            className={`flex justify-start align-middle !ml-0 ${
              activeTitle === 'Auto Moved'
                ? '!border !border-solid !border-[#389e0d]'
                : ''
            }`}
            onClick={() => {
              setTableFilterByStatus({
                value: 'Auto Moved Assets',
                name: 'autoMoved=true',
              });
              setActiveTitle('Auto Moved');
            }}
          >
            <span className="self-center">Auto Moved </span>
            <span className="self-center mx-2 text-ncr-brand-dark-teal px-3 py-1 text-md rounded-md bg-ncr-brand-light-teal text-center">
              {singleClient?.autoMovedAssetCount === undefined
                ? 0
                : singleClient?.autoMovedAssetCount}
            </span>
          </Button>
          <Button
            size="large"
            className={`flex justify-start align-middle !ml-0 ${
              activeTitle === 'Action Required'
                ? '!border !border-solid !border-[#d4b106]'
                : ''
            }`}
            onClick={() => {
              setTableFilterByStatus({
                value: 'Action Required Assets',
                name: 'actionRequired=true',
              });
              setActiveTitle('Action Required');
            }}
          >
            <span className="self-center">Action Required </span>
            <span className="self-center mx-2 text-ncr-brand-dark-teal px-3 py-1 text-md rounded-md bg-ncr-brand-light-teal text-center">
              {singleClient?.actionRequiredAssetCount === undefined
                ? 0
                : singleClient?.actionRequiredAssetCount}
            </span>
          </Button>
          <Button
            size="large"
            className={`flex justify-start align-middle !rounded-r-md !ml-0 ${
              activeTitle === 'Total'
                ? '!border !border-solid !border-ncr-brand-gray-700'
                : ''
            }`}
            onClick={() => {
              setTableFilterByStatus({
                value: 'All Assets',
                name: '',
              });
              setActiveTitle('Total');
            }}
          >
            <span className="self-center">Total</span>
            <span className="self-center mx-2 text-ncr-brand-dark-teal px-3 py-1 text-md rounded-md bg-ncr-brand-light-teal text-center">
              {singleClient?.assetCount || 0}
            </span>
          </Button>
        </Space.Compact>
      </div>
      <NCRAssetTable
        tableTitle={tableTitle}
        tableAction={getSingleAssetView}
        isCustomer
        tableFilter={tableFilter}
      />
    </>
  );
};

export default NCRClientHome;
