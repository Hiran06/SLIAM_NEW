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

import AssetsService from '../../../APIServices/AssetsService';
import { ServiceType } from '../../../models/ServiceType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData: ServiceType[];
  columnParams?: ColumnsType<ServiceType>;
}

const ServicesTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
}) => {
  const [data, setData] = useState<ServiceType[]>(tableData!);
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const columns: ColumnsType<ServiceType> = [
    {
      title: 'Entitlements Number',
      dataIndex: 'serviceNbr',
      key: 'serviceNbr',
    },
    {
      title: 'Entitlements Category',
      dataIndex: 'serviceCategory',
      key: 'serviceCategory',
    },
    {
      title: 'Entitlements Description',
      dataIndex: 'serviceDesc',
      key: 'serviceDesc',
    },
    {
      title: 'Entitlements Site',
      dataIndex: 'siteId',
      key: 'siteId',
    },
    {
      title: 'Entitlements Status',
      dataIndex: 'active',
      key: 'active',
      render: (text) => (
        <Tag color={text ? 'green' : 'red'}>{text ? 'Active' : 'Inactive'}</Tag>
      ),
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Card title="Entitlements" className="h-full">
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={tableData}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default ServicesTable;
