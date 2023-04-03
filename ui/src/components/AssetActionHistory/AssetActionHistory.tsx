import { type } from 'os';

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
import { CustomerType } from '../../models/CustomerType';
import { ServiceType } from '../../models/ServiceType';
import { SiteType } from '../../models/SiteType';
import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';
import { moveHistory1 } from '../NCR/SingleAsset/SampleMoveHistory';

interface AssetActionHistoryProps {
  mapData?: any;
  mapHistoryData?: any;
  singleAsset?: any;
  tab?: string;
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

type ActionType = {
  actionOwner: string;
  customer: CustomerType;
  historyStateId: string;
  retired: boolean;
  services: string[];
  site: SiteType;
  softwareKeyId: string;
  status: string;
  updatedAt: string;
};

const AssetActionHistory: React.FC<AssetActionHistoryProps> = ({
  mapData,
  mapHistoryData,
  singleAsset,
  tab,
}) => {
  const [assetHistory, setAssetHistory] = useState([]);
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
      const response = await AssetsService.getAssetHistory(singleAsset.id!);
      setAssetHistory(response.data);
      console.log(response.data);
    } catch (error) {
      setAssetHistory([]);
      console.log(error);
    }
  };

  useEffect(() => {
    if (tab === 'asset-history') {
      getAssetHistory();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab]);

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[1] + p[2] + p[0]);
  };

  const columns: ColumnsType<ActionType> = [
    {
      title: 'Action Owner',
      dataIndex: 'actionOwner',
      key: 'actionOwner',
    },
    // {
    //   title: 'Services',
    //   dataIndex: 'services',
    //   key: 'services',
    //   render: (services: string[]) => {
    //     if (services.length > 0 && services !== undefined) {
    //       return (
    //         services.map((service, index) => {
    //           return (
    //             // eslint-disable-next-line react/no-array-index-key
    //             <Tag key={index}>{service}</Tag>
    //           );
    //         }),
    //         (<></>)
    //       );
    //     }
    //   },
    // },
    // {
    //   title: 'Site',
    //   dataIndex: 'site',
    //   key: 'site',
    //   // render: (site: SiteType) => <>{site.id}</>,
    // },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'PendingApproval') {
          color = 'blue';
          text = 'Pending Approval';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag
            color={color}
            key={status}
            style={{ textTransform: 'capitalize' }}
          >
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      sortDirections: ['descend', 'ascend'],
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.updatedAt!) - convertDate(b.updatedAt!),
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Card title="Asset History">
          <Table
            columns={columns}
            rowKey={(record) => record.historyStateId!}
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
