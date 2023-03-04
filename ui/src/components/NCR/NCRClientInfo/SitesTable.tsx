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

import { SiteType } from '../../../models/SiteType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const SitesTable = () => {
  const [data, setData] = useState<SiteType[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const getSingleSiteView = () => {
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
      render: (_, { siteStatus }) => {
        let color = 'green';
        if (siteStatus === 'inactive') {
          color = 'volcano';
        }
        if (siteStatus === 'pending approval') {
          color = 'yellow';
        }
        return (
          <Tag color={color} key={siteStatus}>
            {siteStatus.toUpperCase()}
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
