import React from 'react';

import {
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';

import { ServiceType } from '../../../models/ServiceType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData?: any;
}

const ServicesTable: React.FC<tableDataProps> = ({ tableData }) => {
  const columns: ColumnsType<ServiceType> = [
    {
      title: 'Service Contracts Number',
      dataIndex: 'serviceNbr',
      key: 'serviceNbr',
    },
    {
      title: 'Service Contracts Description',
      dataIndex: 'serviceDesc',
      key: 'serviceDesc',
    },
    {
      title: 'Service Contracts Status',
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
        <Card
          title={
            <span className="text-2xl font-normal">Service Contracts</span>
          }
          className="h-full"
        >
          <Table
            rowHoverable={false}
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={tableData}
            pagination={false}
            locale={{
              emptyText: <Empty description="No Service Contracts" />,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default ServicesTable;
