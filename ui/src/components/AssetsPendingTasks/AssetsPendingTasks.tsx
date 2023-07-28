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
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useQuery, useQueryClient } from 'react-query';
import { useLocation, useNavigate } from 'react-router-dom';

import AssetService from '../../APIServices/AssetService';
import useAxiosPrivate from '../../hooks/useAxiosPrivate';
import { AssetType } from '../../models/AssetType';
import { CustomerType } from '../../models/CustomerType';
import { ServiceType } from '../../models/ServiceType';
import { SiteType } from '../../models/SiteType';
import Loader from '../Loader/Loader';
import AssetTable from '../NCR/NCRAssetTable/NCRAssetTable';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface AssetPendingTasksProps {
  assetId: string;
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

const AssetPendingTasks: React.FC<AssetPendingTasksProps> = ({ assetId }) => {
  const [api, contextHolder] = notification.useNotification();
  const [approvalLoading, setApprovalLoading] = useState(false);
  const [rejectLoading, setRejectLoading] = useState(false);
  const location = useLocation();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);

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
  const { data: pendingItems, isLoading } = useQuery(
    ['pendingItems', assetId],
    () => AssetService.getPendingItems(assetId, page, size)
  );

  const setAcceptProposal = async (assetNum: string, proposalID: string) => {
    setApprovalLoading(true);
    try {
      axiosPrivate({
        method: 'PATCH',
        url: `assets/${assetNum}/proposal/${proposalID}/accept`,
      }).then((response) => {
        setApprovalLoading(false);
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset proposal accepted successfully'
        );
        queryClient.clear();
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
        method: 'PATCH',
        url: `assets/${assetNum}/proposal/${proposalID}/reject`,
      }).then((response) => {
        setApprovalLoading(false);
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset proposal rejected successfully'
        );
        setRejectLoading(false);
        queryClient.clear();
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
              onClick={() =>
                setAcceptProposal(record.assetId, record.proposalId)
              }
            >
              Accept
            </Button>

            <Button
              size="small"
              type="primary"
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
    queryClient.invalidateQueries('pendingItems');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [assetId]);
  return (
    <Row className="h-full">
      {contextHolder}
      <Col span={24}>
        <Card title="Pending Tasks">
          <>
            <>
              <Table
                columns={columns}
                rowKey={(record) => record.proposalId}
                dataSource={pendingItems?.data}
                loading={isLoading}
                locale={{
                  emptyText: (
                    <Empty description="No pending tasks associated with this asset" />
                  ),
                }}
                pagination={{
                  defaultPageSize: 10,
                  total: Number(pendingItems?.headers['x-total-count']),
                  pageSizeOptions: ['10', '20', '50', '100'],
                  showSizeChanger: true,
                  hideOnSinglePage:
                    Number(pendingItems?.headers['x-total-count']) <= size,
                }}
              />
            </>
          </>
        </Card>
      </Col>
    </Row>
  );
};

export default AssetPendingTasks;
