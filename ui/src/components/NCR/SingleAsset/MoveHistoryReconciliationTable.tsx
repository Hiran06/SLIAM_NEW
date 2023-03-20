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
      title: 'Serial',
      dataIndex: 'serialNbr',
      key: 'serialNbr',
    },
    {
      title: 'Location Status',
      dataIndex: 'status',
      key: 'status',
      // render: (text, { status }) => {
      //   let color = 'green';
      //   if (status === 'Rejected') {
      //     color = 'volcano';
      //   }
      //   if (status === 'Pending') {
      //     color = 'blue';
      //   }
      //   if (status === 'service change') {
      //     color = 'yellow';
      //   }
      //   return (
      //       <Tag color={color} key={status}>
      //         {text}
      //       </Tag>
      //   );
      // },
    },
    {
      title: 'Site Address',
      dataIndex: 'address',
      key: 'address',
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
