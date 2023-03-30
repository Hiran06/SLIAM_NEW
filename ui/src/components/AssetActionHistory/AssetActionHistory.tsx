import React, { useState, useEffect } from 'react';

import {
  Card,
  Col,
  Empty,
  Row,
  Table,
  TablePaginationConfig,
  Tabs,
  TabsProps,
  Tag,
} from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import AssetsService from '../../APIServices/AssetsService';
import { AssetMoveHistoryType } from '../../models/AssetMoveHistoryType';
import { AssetType } from '../../models/AssetType';
import { SiteType } from '../../models/SiteType';
import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';
import { moveHistory1 } from '../NCR/SingleAsset/SampleMoveHistory';

interface AssetActionHistoryProps {
  mapData?: any;
  mapHistoryData?: any;
  singleAsset?: any;
}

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

const AssetActionHistory: React.FC<AssetActionHistoryProps> = ({
  mapData,
  mapHistoryData,
  singleAsset,
}) => {
  const [assetHistory, setAssetHistory] = useState<SiteType[]>([]);
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getAssetHistory = async () => {
    try {
      const response = await AssetsService.getAssetHistory(singleAsset.id);
      setAssetHistory(response.data);
      console.log(response.data);
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    getAssetHistory();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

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
        <Card title="Asset History">
          <Table
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={assetHistory}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default AssetActionHistory;
