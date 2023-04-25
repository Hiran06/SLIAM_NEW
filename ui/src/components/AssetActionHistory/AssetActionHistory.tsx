import { type } from 'os';

import React, { useState, useEffect } from 'react';

import { Card, Col, Row, Table, TablePaginationConfig, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { FilterValue } from 'antd/lib/table/interface';

import useAxiosPrivate from '../../hooks/useAxiosPrivate';
import { AssetMoveHistoryType } from '../../models/AssetMoveHistoryType';
import { AssetType } from '../../models/AssetType';
import { CustomerType } from '../../models/CustomerType';
import { SiteType } from '../../models/SiteType';

interface AssetActionHistoryProps {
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
  const axiosPrivate = useAxiosPrivate();
  const getAssetHistory = async (pageParams: any, filters?: any) => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `assets/${singleAsset.id!}/history`,
        params: {
          filters,
          page: pageParams.current - 1,
          pageSize: pageParams.pageSize,
        },
      }).then((response) => {
        setAssetHistory(response.data);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error) {
      setAssetHistory([]);
      console.log(error);
    }
  };

  useEffect(() => {
    if (tab === 'asset-history') {
      getAssetHistory(tableParams.pagination);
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
