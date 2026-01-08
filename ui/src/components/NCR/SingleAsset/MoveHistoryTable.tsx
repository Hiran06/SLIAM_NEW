/* eslint-disable no-prototype-builtins */
/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useState } from 'react';

import { Row, Col, Table, TablePaginationConfig, Tag, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';

import { AssetMoveHistoryType } from '../../../models/AssetMoveHistoryType';
import { AssetType } from '../../../models/AssetType';
import { SiteType } from '../../../models/SiteType';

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
    const newTableData = [];
    let isPreviousSite = {};

    if (pastTableData) {
      for (let i = 0; i < pastTableData?.length; i += 1) {
        newTableData.push(pastTableData[i]);
        if (i === pastTableData.length - 1) {
          if (pastTableData[i]?.previousSite?.addressLine1) {
            isPreviousSite = { isPreviousSite: pastTableData[i]?.previousSite };
            newTableData.push(isPreviousSite);
          }
        }
      }
    }

    return newTableData;
  };

  const columns: ColumnsType<any> = [
    {
      title: 'Date',
      dataIndex: 'lastScannedTimeStamp',
      key: 'lastScannedTimeStamp',
      width: '10%',
      render: (text, record) => {
        if (record?.lastScannedTimeStamp === undefined) {
          return <span>{record?.updatedAt?.split('T')[0] || ''}</span>;
        }
        return <span>{text?.split('T')[0]}</span>;
      },
    },
    {
      title: 'Site Coordinates',
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
      width: '15%',
      render: (_text, record) => {
        if (record?.site?.geotag) {
          return record?.site?.geotag[0]?.concat(', ', record?.site?.geotag[1]);
        }
        return '';
      },
    },
    {
      title: 'Site Address',
      dataIndex: 'addressLine1',
      key: 'addressLine1',
      render: (_text, record) => {
        return `${record?.site?.addressLine1}, ${record?.site?.city || ''}, ${
          record?.site?.state || ''
        } ${record?.site?.postalCode || ''}`;
      },
    },
    {
      title: 'NCR Site ID',
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
      width: '15%',
      render: (_text, record) => {
        return record?.site?.ncrSiteId;
      },
    },
    {
      title: 'Location Status',
      dataIndex: 'siteStatus',
      key: 'siteStatus',
      width: '15%',
      render: (_text, record) => {
        let color = 'gray';
        let displayText = 'NO STATUS';
        if (
          record.locationVerificationStatus &&
          record.locationVerificationStatus === 'Verified'
        ) {
          color = 'green';
          displayText = 'Verified';
        } else if (
          record.locationVerificationStatus &&
          record.locationVerificationStatus === 'UnVerified'
        ) {
          color = 'volcano';
          displayText = 'UnVerified';
        } else {
          color = 'volcano';
          displayText = 'UnVerified';
        }
        return <Tag color={color}>{displayText}</Tag>;
      },
    },
  ];

  const columnsHistory: ColumnsType<any> = [
    {
      title: 'Date',
      dataIndex: 'lastScannedTimeStamp',
      key: 'lastScannedTimeStamp',
      width: '10%',
      render: (_text, record) => {
        if (record?.hasOwnProperty('isPreviousSite')) {
          if (record?.isPreviousSite?.lastScannedTimeStamp === undefined) {
            return (
              <span>
                {record?.isPreviousSite?.updatedAt?.split('T')[0] || ''}
              </span>
            );
          }
          return (
            <span>
              {record?.isPreviousSite?.lastScannedTimeStamp?.split('T')[0] ||
                ''}
            </span>
          );
        }
        if (record?.lastScannedTimeStamp === undefined) {
          return <span>{record?.updatedAt?.split('T')[0] || ''}</span>;
        }
        return <span>{record?.lastScannedTimeStamp?.split('T')[0] || ''}</span>;
      },
    },
    {
      title: 'Geotag Coordinates',
      dataIndex: 'postalCode',
      key: 'postalCode',
      width: '15%',
      render: (_text, record) => {
        if (record?.hasOwnProperty('isPreviousSite')) {
          if (record?.isPreviousSite?.geotag) {
            return record?.isPreviousSite?.geotag[0].concat(
              ', ',
              record?.isPreviousSite?.geotag[1]
            );
          }
        }
        if (record?.site?.geotag) {
          return record?.site?.geotag[0].concat(', ', record?.site?.geotag[1]);
        }
        return '';
      },
    },
    {
      title: 'Site Address',
      dataIndex: 'addressLine1',
      key: 'addressLine1',
      render: (_text, record) => {
        if (record.hasOwnProperty('isPreviousSite')) {
          return `${record?.isPreviousSite?.addressLine1}, ${
            record?.isPreviousSite?.city || ''
          }, ${record?.isPreviousSite?.state || ''} ${
            record?.isPreviousSite?.postalCode || ''
          }`;
        }
        return `${record?.site?.addressLine1}, ${record?.site?.city || ''}, ${
          record?.site?.state || ''
        } ${record?.site?.postalCode || ''}`;
      },
    },
    {
      title: 'NCR Site ID',
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
      width: '15%',
      render: (_text, record) => {
        if (record.hasOwnProperty('isPreviousSite')) {
          return record?.isPreviousSite?.ncrSiteId;
        }
        return record?.site?.ncrSiteId;
      },
    },
    {
      title: 'Location Status',
      dataIndex: 'siteStatus',
      key: 'siteStatus',
      width: '15%',
      render: (_text, record) => {
        let color = 'gray';
        let displayText = 'NO STATUS';
        if (record.hasOwnProperty('isPreviousSite')) {
          if (
            record.locationVerificationStatus &&
            record.locationVerificationStatus === 'Verified'
          ) {
            color = 'green';
            displayText = 'Verified';
          } else if (
            record.locationVerificationStatus &&
            record.locationVerificationStatus === 'UnVerified'
          ) {
            color = 'volcano';
            displayText = 'UnVerified';
          } else {
            color = 'volcano';
            displayText = 'UnVerified';
          }
          return <Tag color={color}>{displayText}</Tag>;
        }

        if (
          record.locationVerificationStatus &&
          record.locationVerificationStatus === 'Verified'
        ) {
          color = 'green';
          displayText = 'Verified';
        } else if (
          record.locationVerificationStatus &&
          record.locationVerificationStatus === 'UnVerified'
        ) {
          color = 'volcano';
          displayText = 'UnVerified';
        } else {
          color = 'volcano';
          displayText = 'UnVerified';
        }

        return <Tag color={color}>{displayText}</Tag>;
      },
    },
  ];

  return (
    <Row>
      <Col span={24}>
        <div title="Current Site" className="p-4">
          <h4 className="font-semibold my-2 text-xl">Current Site</h4>
          <Table
            rowHoverable={false}
            columns={columnParams || columns}
            rowKey={(record) => record.id}
            dataSource={[currentTableData]}
            pagination={false}
            loading={isLoading}
            locale={{
              emptyText: <Empty description="No location data" />,
            }}
          />
        </div>
        <div title="Geotag History" className=" p-4">
          <h4 className="font-semibold my-2 text-xl">Geotag History</h4>
          <Table
            rowHoverable={false}
            columns={columnsHistory}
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
        </div>
      </Col>
    </Row>
  );
};

export default MoveHistoryTable;
