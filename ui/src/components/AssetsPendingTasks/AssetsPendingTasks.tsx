import React, { useEffect, useState } from 'react';

import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import AssetsService from '../../APIServices/AssetsService';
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

const AssetPendingTasks: React.FC<AssetPendingTasksProps> = ({ assetID }) => {
  const [pendingItems, setPendingItems] = useState<[]>();
  const [loading, setLoading] = useState(false);
  const [loadingItems, setLoadingItems] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const getPendingItems = async (value: string) => {
    setLoadingItems(true);
    try {
      const response = await AssetsService.getPendingActions(value);
      setPendingItems(response.data);
      console.log(response);
      setLoadingItems(false);
    } catch (error) {
      console.log(error);
      setLoadingItems(false);
    }
  };

  const setAcceptProposal = async (assetNum: string, proposalID: string) => {
    try {
      const response = await AssetsService.acceptProposal(assetNum, proposalID);
      console.log(response);
    } catch (error) {
      console.log(error);
    }
  };

  const setRejectProposal = async (assetNum: string, proposalID: string) => {
    try {
      const response = await AssetsService.rejectProposal(assetNum, proposalID);
      console.log(response);
    } catch (error) {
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
    {
      title: 'Context',
      dataIndex: 'reason',
      key: 'reason',
    },
    {
      title: '',
      key: 'cta',
      render: (_, record: any) => {
        return (
          <Space size="middle">
            <Button
              size="small"
              type="primary"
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
    getPendingItems(assetID);
    console.log(assetID, 'id');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [assetID]);
  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Pending Tasks" className="h-full">
          {loadingItems ? (
            <Loader />
          ) : (
            <Table
              columns={columns}
              rowKey={(record) => record.proposalId}
              dataSource={pendingItems}
              pagination={tableParams.pagination}
              loading={loading}
            />
          )}
        </Card>
      </Col>
    </Row>
  );
};

export default AssetPendingTasks;
