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
import { AssetMoveHistoryType } from '../../../models/AssetMoveHistoryType';
import { AssetType } from '../../../models/AssetType';
import { CustomerType } from '../../../models/CustomerType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import { SiteType } from '../../../models/SiteType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  currentTableData: AssetType;
  pastTableData: AssetMoveHistoryType[];
  columnParams?: ColumnsType<SiteType>;
}

const MoveHistoryTable: React.FC<tableDataProps> = ({
  currentTableData,
  pastTableData,
  columnParams,
}) => {
  const [data, setData] = useState<SiteType[]>([]);
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getTableData = () => {
    const newTableData: SiteType[] = [currentTableData.site!];
    for (let i = 0; i < pastTableData?.length; i += 1) {
      newTableData.push(pastTableData[i].site!);
    }
    return newTableData;
  };

  const columns: ColumnsType<SiteType> = [
    {
      title: 'Location Status',
      dataIndex: 'siteStatus',
      key: 'siteStatus',
      render: (text, { siteStatus }) => {
        let color = 'green';
        text = 'CURRENT';
        if (siteStatus === 'current') {
          color = 'green';
          text = 'CURRENT';
        }
        if (siteStatus === 'recon') {
          color = 'volcano';
          text = 'RECONCILIATION';
        }
        if (siteStatus === 'past') {
          color = 'blue';
          text = 'PAST LOCATION';
        }
        return (
          <Tag color={color} key={siteStatus}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Site Address',
      dataIndex: 'addressLine1',
      key: 'addressLine1',
    },
    {
      title: 'Site ID',
      dataIndex: 'id',
      key: 'id',
    },
    {
      title: 'Move Date',
      dataIndex: 'moveDate',
      key: 'moveDate',
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Card className="h-full">
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={getTableData()}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default MoveHistoryTable;
