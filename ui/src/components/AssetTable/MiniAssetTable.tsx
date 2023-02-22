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

interface ContractType {
  key: string;
  serialNumber: string;
  address: string;
  owner: string;
  status: string;
}
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const contractData: ContractType[] = [
  {
    key: '1',
    serialNumber: 'Z123456',
    address: 'Atlanta, GA',
    owner: 'NCR',
    status: 'pending approval',
  },
  {
    key: '2',
    serialNumber: 'Z18756',
    address: 'Atlanta, GA',
    owner: 'Wells Fargo',
    status: 'pending approval',
  },
  {
    key: '3',
    serialNumber: 'U097877',
    address: 'New York, NY',
    owner: 'Bank of America',
    status: 'pending approval',
  },
  {
    key: '4',
    serialNumber: 'U097237',
    address: 'New York, NY',
    owner: 'Wells Fargo',
    status: 'service change',
  },
  {
    key: '5',
    serialNumber: '1234567',
    address: 'New York, NY',
    owner: 'Wells Fargo',
    status: 'service change',
  },
];

const MiniAssetTable = () => {
  const [data, setData] = useState<ContractType[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 4,
    },
  });

  const getSingleContractView = () => {
    console.log('View Contract');
  };

  const columns: ColumnsType<ContractType> = [
    {
      title: 'Serial Number',
      dataIndex: 'serialNumber',
      key: 'serialNumber',
      render: (text) => <p>{text}</p>,
    },
    {
      title: 'Address',
      dataIndex: 'address',
      key: 'address',
    },

    {
      title: 'Owner',
      dataIndex: 'owner',
      key: 'owner',
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (_, { status }) => {
        let color = 'green';
        if (status === 'pending approval') {
          color = 'volcano';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag color={color} key={status}>
            {status.toUpperCase()}
          </Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Space size="middle">
          <Button onClick={() => getSingleContractView()}>View</Button>
        </Space>
      ),
    },
  ];

  const fetchData = () => {
    setLoading(true);
    setTimeout(() => {
      setData(contractData);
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
      <Col span={8}>
        <Table
          columns={columns}
          rowKey={(record) => record.key}
          dataSource={data}
          pagination={tableParams.pagination}
          loading={loading}
        />
      </Col>
    </Row>
  );
};

export default MiniAssetTable;
