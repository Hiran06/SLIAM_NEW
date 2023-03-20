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
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData: samplePinDataObj[];
  columnParams?: ColumnsType<samplePinDataObj>;
}

const MoveHistoryReconciliationTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
}) => {
  const [data, setData] = useState<samplePinDataObj[]>(tableData!);
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const columns: ColumnsType<samplePinDataObj> = [
    {
      title: 'Location Status',
      dataIndex: 'status',
      key: 'status',
      render: (text, { locationStatus }) => {
        let color = 'green';
        if (locationStatus === 'curr') {
          color = 'green';
          text = 'CURRENT';
        }
        if (locationStatus === 'recon') {
          color = 'volcano';
          text = 'RECONCILIATION';
        }
        if (locationStatus === 'past') {
          color = 'blue';
          text = 'PAST LOCATION';
        }
        return (
          <Tag color={color} key={locationStatus}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Site Address',
      dataIndex: 'address',
      key: 'address',
    },
    {
      title: 'Site ID',
      dataIndex: 'siteId',
      key: 'siteId',
    },
    {
      title: 'Move Date',
      dataIndex: 'moveDate',
      key: 'moveDate',
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Space size="middle">
          <Button> Resolve </Button>
        </Space>
      ),
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Card className="h-full" title="Reconciliation">
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.serial!}
            dataSource={tableData}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default MoveHistoryReconciliationTable;
