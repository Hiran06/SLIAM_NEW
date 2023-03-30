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

interface ContractType {
  key: string;
  serialNumber: string;
  productID: string;
  address: string;
  owner: string;
  lastUpdate: string;
  status: string;
  attachedContract: string;
}
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface PendingData {
  key: string;
  lastUpdate: string;
  status: string;
  reason: string;
}

const PendingData = [
  {
    key: '1',
    lastUpdate: '2021-05-01',
    status: 'pending approval',
    reason: 'Change Location',
  },
];

const AssetPendingTasks = () => {
  const [data, setData] = useState<PendingData[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleContractView = (assetID: string) => {
    navigate(`/dashboard/assets/${assetID}`);
  };

  const columns: ColumnsType<PendingData> = [
    {
      title: 'Task ID',
      dataIndex: 'key',
      key: 'key',
      render: (text) => <p>{text}</p>,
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
        if (status === 'PendingApproval') {
          color = 'blue';
          text = 'Pending Approval';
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
      title: 'Action',
      key: 'action',
      render: (_, record: any) => {
        return (
          <Space size="middle">
            <Button
              size="small"
              type="primary"
              onClick={() => console.log(record)}
            >
              View
            </Button>
          </Space>
        );
      },
    },
  ];

  const fetchData = () => {
    setLoading(true);
    setTimeout(() => {
      setData(PendingData);
      setLoading(false);
      setTableParams({
        ...tableParams,
        pagination: {
          ...tableParams.pagination,
          total: 10,
          // 200 is mock data, you should read it from server
          // total: data.totalCount,
        },
      });
    }, 1000);
  };

  useEffect(() => {
    fetchData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Pending Tasks" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.key}
            dataSource={PendingData}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default AssetPendingTasks;
