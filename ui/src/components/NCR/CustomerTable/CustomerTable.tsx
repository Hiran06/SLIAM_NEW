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

const contractData: ContractType[] = [
  {
    key: '1',
    serialNumber: 'Z123456',
    productID: 'M1234',
    address: 'Atlanta, GA',
    owner: 'NCR',
    lastUpdate: '02/02/2023',
    status: 'pending approval',
    attachedContract: 'true',
  },
  {
    key: '2',
    serialNumber: 'Z18756',
    productID: 'R891234',
    address: 'Atlanta, GA',
    owner: 'Los Angeles, CA',
    lastUpdate: '02/02/2023',
    status: 'pending approval',
    attachedContract: 'true',
  },
  {
    key: '3',
    serialNumber: 'U097877',
    productID: 'T8984',
    address: 'New York, NY',
    owner: 'Wells Fargo',
    lastUpdate: '02/02/2023',
    status: 'pending approval',
    attachedContract: 'true',
  },
  {
    key: '4',
    serialNumber: 'U097237',
    productID: 'B898',
    address: 'New York, NY',
    owner: 'Wells Fargo',
    lastUpdate: '02/02/2023',
    status: 'service change',
    attachedContract: 'true',
  },
];

const CustomerTable = () => {
  const [data, setData] = useState<ContractType[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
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
      title: 'Product ID',
      dataIndex: 'productID',
      key: 'productID',
    },
    {
      title: 'Address',
      dataIndex: 'address',
      key: 'address',
    },

    {
      title: 'Owner',
      dataIndex: 'owner',
      key: 'status',
    },
    {
      title: 'Last Update',
      dataIndex: 'lastUpdate',
      key: 'lastUpdate',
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
      title: 'Attached Contract',
      key: 'attachedContract',
      dataIndex: 'attachedContract',
      render: (_, { attachedContract }) => {
        let color = 'green';
        if (attachedContract === 'false') {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={attachedContract}>
            {attachedContract.toString().toUpperCase()}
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
      <Col span={24}>
        <Card title="Assets" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.key}
            dataSource={data}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default CustomerTable;
