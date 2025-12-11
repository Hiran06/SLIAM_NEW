/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { useQuery } from '@tanstack/react-query';
import {
  Button,
  Card,
  Col,
  Row,
  Tabs,
  notification,
  TabsProps,
  Tag,
  Tooltip,
  Spin,
  Skeleton,
} from 'antd';
import './SingleContract.scss';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { ContractType } from '../../../models/ContractType';
import { convertDate } from '../../../utils/ConvertDate';
import ContractEntitlements from '../../ContractEntitlements/ContractEntitlements';
import ContractAssets from '../../NCRClient/ContractAssets/ContractAssets';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const SingleContract = () => {
  const { setId } = useClient();
  const contractID: string = window.location.pathname.split('/').pop() || '';
  const [api, contextHolder] = notification.useNotification();
  const axiosPrivate = useAxiosPrivate();
  const navigate = useNavigate();

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

  const {
    data: singleContract,
    isLoading,
    refetch,
  } = useQuery({
    queryKey: ['singleContract', contractID],
    queryFn: async () => {
      try {
        const response = await axiosPrivate({
          method: 'GET',
          url: `/contracts/${contractID}`,
        });
        return response.data;
      } catch (error) {
        openNotificationWithIcon(
          'error',
          'Failed to get single contract',
          'Something went wrong please try again later or contact support'
        );
        throw error; // Rethrow to let React Query handle it
      }
    },
  });

  useEffect(() => {
    refetch();
  }, [contractID]);

  const items: TabsProps['items'] = [
    {
      label: 'Service Contracts',
      key: 'services',
      children: (
        <ContractEntitlements contractServices={singleContract?.services} />
      ),
    },
    {
      label: 'Assets',
      key: 'assets',
      children: <ContractAssets assetData={singleContract?.assets!} />,
    },
  ];

  const viewSingleCustomer = (customer: string, contract: string) => {
    setId(customer);
    navigate(`/ncr/customers/${customer}/contracts/${contract}`);
  };

  const contractStatus = (status: string) => {
    if (status === 'ACTIVE') {
      return <Tag color="green">Active</Tag>;
    }
    if (status === 'TERMINATED') {
      return <Tag color="default">Terminated</Tag>;
    }
    if (status === 'EXPIRED') {
      return <Tag color="red">Expired</Tag>;
    }
    if (status === 'HOLD') {
      return <Tag color="orange">Hold</Tag>;
    }
    if (status === 'QA_HOLD') {
      return <Tag color="yellow">Pending</Tag>;
    }

    return <Tag color="default">Other</Tag>;
  };

  return (
    <Row
      gutter={20}
      className="h-full"
      style={{ display: 'flex', flexWrap: 'wrap' }}
    >
      {contextHolder}
      <Col xs={24} xl={5}>
        <Card id="ContractProps" title="Contract Information">
          {isLoading ? (
            <Skeleton />
          ) : (
            <ul className="AssetPropsList">
              <li>
                <p>
                  <span>Contract Status: </span>
                  {contractStatus(singleContract?.status)}
                </p>
              </li>
              <li>
                <p>
                  <span>Contract Number: </span> {singleContract?.contractNbr}
                </p>
              </li>
              <li>
                <p>
                  <span>Contract Modifier: </span>{' '}
                  {singleContract?.contractModifier}
                </p>
              </li>
              <li>
                <p>
                  <span>Contract ID: </span> {singleContract?.ncrId}
                </p>
              </li>
              <li className="view-customer">
                <p>
                  <span>Customer Number: </span>
                  <Tooltip
                    title={
                      singleContract &&
                      singleContract.customer &&
                      singleContract.customer.customerName
                    }
                  >
                    <Button
                      type="link"
                      size="small"
                      onClick={() =>
                        viewSingleCustomer(
                          singleContract?.customer?.id!,
                          singleContract?.id!
                        )
                      }
                    >
                      {singleContract?.customer?.customerNbr}
                    </Button>
                  </Tooltip>
                </p>
              </li>
              <li>
                <p>
                  <span>Category:</span> {singleContract?.category}
                </p>
              </li>
              <li>
                <p>
                  <span>Start Date: </span>
                  {convertDate(singleContract?.startDate)}
                </p>
              </li>
              <li>
                <p>
                  <span>End Date:</span> {convertDate(singleContract?.endDate)}
                </p>
              </li>

              <li>
                <p>
                  <span>Last Updated:</span>{' '}
                  {convertDate(singleContract?.updatedAt)}
                </p>
              </li>
            </ul>
          )}
        </Card>
      </Col>
      <Col xs={24} xl={19}>
        <Tabs
          defaultActiveKey="1"
          id="singleClientContractTabs"
          className="custom-tabs"
          items={items}
        />
        <br />
      </Col>
    </Row>
  );
};

export default SingleContract;
