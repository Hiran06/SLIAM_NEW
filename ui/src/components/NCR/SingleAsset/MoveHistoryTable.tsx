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
  Empty,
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
  reconData: SiteType[];
  columnParams?: ColumnsType<SiteType>;
  isLoading?: boolean;
}

const MoveHistoryTable: React.FC<tableDataProps> = ({
  currentTableData,
  pastTableData,
  reconData,
  columnParams,
  isLoading,
}) => {
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const getTableData = () => {
    const newTableData: SiteType[] = [];
    if (pastTableData) {
      for (let i = 0; i < pastTableData?.length; i += 1) {
        reconData.filter((item) => {
          return item?.ncrSiteId !== pastTableData[i]?.site?.ncrSiteId
            ? newTableData.push(item)
            : null;
        });
        // if last item in array add previous site
        if (i === pastTableData.length - 1) {
          if (pastTableData[i]?.previousSite?.ncrSiteId !== '') {
            newTableData.push(pastTableData[i]?.previousSite!);
          }
        }
      }
    }
    return newTableData;
  };

  const columns: ColumnsType<SiteType> = [
    {
      title: 'Location Status',
      dataIndex: 'siteStatus',
      key: 'siteStatus',
      render: (text, record) => {
        let color = 'gray';
        text = 'NO STATUS';
        if (record?.siteStatus === 'Verified') {
          color = 'green';
          text = 'Verified';
        } else if (record?.siteStatus === 'LocationMismatch') {
          color = 'volcano';
          text = 'LOCATION MISMATCH';
        } else if (record?.siteStatus === 'UnVerified') {
          color = 'volcano';
          text = 'UNVERIFIED';
        }
        return <Tag color={color}>{text}</Tag>;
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
      title: 'Scan / Update Date',
      dataIndex: 'lastScannedTimeStamp',
      key: 'lastScannedTimeStamp',
      render: (text, record) => {
        if (text === undefined) {
          return <span>Updated At: {convertDate(record?.updatedAt)}</span>;
        }
        return <span>Scan Date: {convertDate(text)}</span>;
      },
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <Card title="Current Location">
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record?.ncrSiteId}
            dataSource={[currentTableData?.site!]}
            pagination={false}
            loading={isLoading}
            locale={{
              emptyText: <Empty description="No location data" />,
            }}
          />
        </Card>
      </Col>
      <Col span={24}>
        <Card title="Location History" style={{ marginTop: '20px' }}>
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record?.id}
            dataSource={getTableData()}
            pagination={tableParams.pagination}
            loading={isLoading}
            locale={{
              emptyText: (
                <Empty description="No history associated with this asset" />
              ),
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default MoveHistoryTable;
