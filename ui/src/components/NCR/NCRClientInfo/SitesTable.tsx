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

interface SiteType {
  key: string;
  id: string;
  branchNo: string;
  address: string;
  city: string;
  state: string;
  zip: string;
  lastUpdated: string;
  status: string;
}
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const contractData: SiteType[] = [
  {
    key: '1',
    id: 'Z123456',
    branchNo: 'M1234',
    address: '1088 Peachtree St NE',
    city: 'Atlanta',
    state: 'GA',
    zip: '30309',
    status: 'pending approval',
    lastUpdated: '02/02/2023',
  },
  {
    key: '2',
    id: 'Z18756',
    branchNo: 'R891234',
    address: '35 Broad St NW',
    city: 'Atlanta',
    state: 'GA',
    zip: '30303',
    status: 'active',
    lastUpdated: '02/02/2023',
  },
  {
    key: '3',
    id: 'U097877',
    branchNo: 'T8984',
    address: '115 W 42nd St',
    city: 'New York',
    state: 'NY',
    zip: '10036',
    status: 'inactive',
    lastUpdated: '02/02/2023',
  },
  {
    key: '4',
    id: 'U097237',
    branchNo: 'B898',
    address: '800 6th Ave',
    city: 'New York',
    state: 'NY',
    zip: '10001',
    status: 'active',
    lastUpdated: '02/02/2023',
  },
];

const SitesTable = () => {
  const [data, setData] = useState<SiteType[]>();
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

  const columns: ColumnsType<SiteType> = [
    {
      title: 'Site ID',
      dataIndex: 'id',
      key: 'id',
      render: (text) => <p>{text}</p>,
    },
    {
      title: 'Branch Number',
      dataIndex: 'branchNo',
      key: 'branchNo',
    },
    {
      title: 'Address',
      dataIndex: 'address',
      key: 'address',
    },
    {
      title: 'City',
      dataIndex: 'city',
      key: 'city',
    },
    {
      title: 'State/Province',
      dataIndex: 'state',
      key: 'state',
    },
    {
      title: 'Zip',
      dataIndex: 'zip',
      key: 'zip',
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (_, { status }) => {
        let color = 'green';
        if (status === 'inactive') {
          color = 'volcano';
        }
        if (status === 'pending approval') {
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
      title: 'Last Updated',
      dataIndex: 'lastUpdated',
      key: 'lastUpdated',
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
        <Card title="Site Locations" className="h-full">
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

export default SitesTable;
