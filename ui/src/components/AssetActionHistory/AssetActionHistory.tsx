import { type } from 'os';

import React, { useState, useEffect } from 'react';

import { Card, Col, Row, Table, TablePaginationConfig, Tag } from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useQuery } from 'react-query';

import AssetService from '../../APIServices/AssetService';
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
  locationUpdated: boolean;
  contractUpdated: boolean;
  ownerUpdated: boolean;
  serviceUpdated: boolean;
};

const AssetActionHistory: React.FC<AssetActionHistoryProps> = ({
  singleAsset,
  tab,
}) => {
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);

  const { data: assetHistory, isLoading } = useQuery(
    ['assetHistory', page, pageSize, singleAsset],
    () => AssetService.getAssetHistory(singleAsset.id, page, pageSize)
  );

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

  function formatDateTime(dateTimeString: any) {
    const dateTime = new Date(dateTimeString);

    const month = String(dateTime.getMonth() + 1).padStart(2, '0');
    const day = String(dateTime.getDate()).padStart(2, '0');
    const year = dateTime.getFullYear();
    const time = dateTime.toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    });

    const formattedDate = `${month}/${day}/${year}`;
    const sortableTime = dateTime.getTime();

    return { date: formattedDate, sortableTime, time };
  }

  const columns: ColumnsType<ActionType> = [
    {
      title: 'Action Owner',
      dataIndex: 'actionOwner',
      key: 'actionOwner',
    },
    {
      title: 'Contract Update',
      dataIndex: 'contractUpdated',
      key: 'contractUpdated',
      render: (text, { contractUpdated }) => {
        let color = 'green';
        if (contractUpdated === true) {
          color = 'purple';
          text = 'Contract Updated';
        } else {
          color = 'green';
          text = 'false';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Location Update',
      dataIndex: 'locationUpdated',
      key: 'locationUpdated',
      render: (text, { locationUpdated }) => {
        let color = 'green';
        if (locationUpdated === true) {
          color = 'purple';
          text = 'Auto Moved';
        } else {
          color = 'green';
          text = 'false';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Owner Update',
      dataIndex: 'ownerUpdated',
      key: 'ownerUpdated',
      render: (text, { ownerUpdated }) => {
        let color = 'green';
        if (ownerUpdated === true) {
          color = 'purple';
          text = 'Owner Updated';
        } else {
          color = 'green';
          text = 'false';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Service Update',
      dataIndex: 'serviceUpdated',
      key: 'serviceUpdated',
      render: (text, { serviceUpdated }) => {
        let color = 'green';
        if (serviceUpdated) {
          color = 'purple';
          text = 'Service Updated';
        } else {
          color = 'green';
          text = 'false';
        }

        return (
          <Tag color={color} key={text} style={{ textTransform: 'capitalize' }}>
            {text}
          </Tag>
        );
      },
    },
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
          color = 'yellow';
          text = 'Pending Approval';
        }
        if (status === 'serviceChange') {
          color = 'green';
        }
        if (status === 'Initialized') {
          color = 'blue';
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
      render: (time: any) => {
        const formattedDateTime = formatDateTime(time);
        return formattedDateTime.date;
      },
      sorter: (a: any, b: any) => a.updatedAt! - b.updatedAt!,
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Card title="Asset History">
          <Table
            columns={columns}
            rowKey={(record) => record.historyStateId!}
            dataSource={assetHistory?.data}
            onChange={handleChange}
            loading={isLoading}
            pagination={{
              defaultPageSize: 10,
              total: Number(assetHistory?.headers['x-total-count']),
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default AssetActionHistory;
