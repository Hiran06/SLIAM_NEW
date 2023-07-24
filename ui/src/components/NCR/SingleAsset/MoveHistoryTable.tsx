/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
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

import { AssetMoveHistoryType } from '../../../models/AssetMoveHistoryType';
import { AssetType } from '../../../models/AssetType';
import { CustomerType } from '../../../models/CustomerType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import { SiteType } from '../../../models/SiteType';
import { convertDate } from '../../../utils/ConvertDate';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  currentTableData?: AssetType;
  pastTableData: AssetMoveHistoryType[];
  reconData?: SiteType[];
  columnParams?: ColumnsType<SiteType>;
}

const MoveHistoryTable: React.FC<tableDataProps> = ({
  currentTableData,
  pastTableData,
  reconData,
  columnParams,
}) => {
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const getTableData = () => {
    const newTableData: SiteType[] = [];
    if (currentTableData) {
      newTableData.push(currentTableData?.site!);
    }
    if (reconData) {
      for (let i = 0; i < reconData?.length!; i += 1) {
        newTableData.push(reconData![i]);
      }
    }
    if (pastTableData) {
      for (let i = 0; i < pastTableData?.length; i += 1) {
        newTableData.push(pastTableData[i].previousSite!);
        newTableData.push(pastTableData[i].site!);
      }
    }
    return newTableData;
  };

  const columns: ColumnsType<SiteType> = [
    {
      title: 'Location Status',
      dataIndex: 'siteStatus',
      key: 'siteStatus',
      render: (text, { siteStatus }) => {
        let color = 'gray';
        text = 'NO STATUS';
        if (siteStatus === 'Verified') {
          color = 'green';
          text = 'CURRENT';
        } else if (siteStatus === 'LocationMismatch') {
          color = 'volcano';
          text = 'LOCATION MISMATCH';
        } else if (siteStatus === 'UnVerified') {
          color = 'volcano';
          text = 'UNVERIFIED';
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
      title: 'NCR Site ID',
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
    },
    {
      title: 'Site Coordinates',
      dataIndex: 'geotag',
      key: 'geotag',
      render: (record) => {
        if (record) {
          return record[0]?.concat(', ', record[1]);
        }
        return 'no data';
      },
    },
    {
      title: 'Scan Date',
      dataIndex: 'lastScannedTimeStamp',
      key: 'lastScannedTimeStamp',
      render: (text) => {
        if (text !== undefined) {
          return convertDate(text);
        }
        return 'No data';
      },
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Table
          columns={columnParams || columns}
          rowKey={(record) => record.id!}
          dataSource={getTableData()}
          pagination={tableParams.pagination}
          loading={loading}
        />
      </Col>
    </Row>
  );
};

export default MoveHistoryTable;
