import React, { useEffect, useState } from 'react';

import { SmileOutlined } from '@ant-design/icons';
import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
  notification,
  Result,
  Alert,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useLocation, useNavigate } from 'react-router-dom';

import useAxiosPrivate from '../../hooks/useAxiosPrivate';
import { AssetType } from '../../models/AssetType';
import { CustomerType } from '../../models/CustomerType';
import { ServiceType } from '../../models/ServiceType';
import { SiteType } from '../../models/SiteType';
import Loader from '../Loader/Loader';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface AssetPendingTasksProps {
  assetID: string;
  tab?: string;
  getSingleAsset: any;
  updated?: boolean;
  singleAsset?: AssetType;
}

type PendingData = {
  action: string;
  actionOwner: string;
  assetId: string;
  createdAt: string;
  customer: CustomerType;
  proposalId: string;
  retired: string;
  services: ServiceType[];
  site: SiteType;
  softwareKeyId: string;
  status: string;
  updatedAt: string;
};

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const AssetPendingTasks: React.FC<AssetPendingTasksProps> = ({
  assetID,
  tab,
  getSingleAsset,
  updated,
  singleAsset,
}) => {
  const [pendingItems, setPendingItems] = useState<[]>();
  const [loading, setLoading] = useState(false);
  const [loadingItems, setLoadingItems] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [approvalLoading, setApprovalLoading] = useState(false);
  const [rejectLoading, setRejectLoading] = useState(false);
  const location = useLocation();
  const url = location.pathname;

  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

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
  const axiosPrivate = useAxiosPrivate();
  const getPendingItems = async (pageParams: any, value: string) => {
    setLoadingItems(true);
    try {
      axiosPrivate({
        method: 'GET',
        url: `assets/${value}/pending-action`,
        params: {
          page: pageParams.current - 1,
          pageSize: pageParams.pageSize,
        },
      }).then((response) => {
        setPendingItems(response.data);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
        setLoadingItems(false);
        if (!url.endsWith('ncr')) {
          getSingleAsset();
        }
      });
    } catch (error) {
      setLoadingItems(false);
      console.log(error);
    }
  };

  const setAcceptProposal = async (assetNum: string, proposalID: string) => {
    setApprovalLoading(true);
    try {
      axiosPrivate({
        method: 'PUT',
        url: `assets/${assetNum}/proposal/${proposalID}/accept`,
      }).then((response) => {
        setApprovalLoading(false);
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset proposal accepted successfully'
        );
        getPendingItems(tableParams.pagination, assetID);
      });
    } catch (error) {
      openNotificationWithIcon('error', 'Failed', 'Asset proposal failed');
      setApprovalLoading(false);
      console.log(error);
    }
  };

  const setRejectProposal = async (assetNum: string, proposalID: string) => {
    setRejectLoading(true);
    try {
      axiosPrivate({
        method: 'PUT',
        url: `assets/${assetNum}/proposal/${proposalID}/reject`,
      }).then((response) => {
        setApprovalLoading(false);
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset proposal rejected successfully'
        );
        setRejectLoading(false);
        getPendingItems(tableParams.pagination, assetID);
      });
    } catch (error) {
      openNotificationWithIcon('error', 'Failed', 'Asset proposal failed');
      setRejectLoading(false);
      console.log(error);
    }
  };

  const columns: ColumnsType<PendingData> = [
    {
      title: 'Action',
      dataIndex: 'action',
      key: 'action',
      render: (text) => <span>{text}</span>,
    },
    {
      title: 'Owner',
      dataIndex: 'actionOwner',
      key: 'actionOwner',
      render: (text) => <span>{text}</span>,
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.status?.includes(value),
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'Proposed') {
          color = 'blue';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag
            color={color}
            key={status}
            style={{ textTransform: 'capitalize' }}
          >
            {text}
          </Tag>
        );
      },
    },
    // {
    //   title: 'Context',
    //   dataIndex: 'reason',
    //   key: 'reason',
    // },
    {
      title: '',
      key: 'cta',
      render: (_, record: any) => {
        return (
          <Space size="middle">
            <Button
              size="small"
              type="primary"
              loading={approvalLoading}
              disabled={singleAsset?.actionRequired === true}
              onClick={() =>
                setAcceptProposal(record.assetId, record.proposalId)
              }
            >
              Accept
            </Button>

            <Button
              size="small"
              type="primary"
              disabled={singleAsset?.actionRequired === true}
              danger
              loading={rejectLoading}
              onClick={() =>
                setRejectProposal(record.assetId, record.proposalId)
              }
            >
              Reject
            </Button>
          </Space>
        );
      },
    },
  ];

  useEffect(() => {
    if (tab === 'pending-tasks' && assetID !== undefined) {
      getPendingItems(tableParams.pagination, assetID);
    }
    if (updated && assetID !== undefined) {
      getPendingItems(tableParams.pagination, assetID);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [assetID, tab, updated]);

  useEffect(() => {
    if (assetID !== undefined) {
      getPendingItems(tableParams.pagination, assetID);
    }

    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [assetID]);
  return (
    <Row className="h-full">
      {contextHolder}
      <Col span={24}>
        <Card title="Pending Tasks">
          {loadingItems ? (
            <Loader />
          ) : (
            <>
              {pendingItems?.length === 0 ? (
                <Result
                  icon={<SmileOutlined />}
                  title="Great, no actions pending!"
                  extra={<Button type="primary">Next</Button>}
                />
              ) : (
                <>
                  {singleAsset?.actionRequired && (
                    <>
                      <Alert
                        message="Asset has required actions, please resolve before proceeding"
                        type="warning"
                        showIcon
                      />
                      <br />
                    </>
                  )}
                  <Table
                    columns={columns}
                    rowKey={(record) => record.proposalId}
                    dataSource={pendingItems}
                    pagination={tableParams.pagination}
                    loading={loading}
                  />
                </>
              )}
            </>
          )}
        </Card>
      </Col>
    </Row>
  );
};

export default AssetPendingTasks;
