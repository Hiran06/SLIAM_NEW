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
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  currentTableData?: AssetType;
  pastTableData: AssetMoveHistoryType[];
  columnParams?: ColumnsType<SiteType>;
  isLoading?: boolean;
}

const MoveHistoryTable: React.FC<tableDataProps> = ({
  currentTableData,
  pastTableData,
  columnParams,
  isLoading,
}) => {
  const { pageSize: defaultPageSize } = useUserPreferences();
  const tableParams = {
    pagination: {
      current: 1,
      pageSize: defaultPageSize,
    },
  };

  const getTableData = () => {
    if (pastTableData && pastTableData.length > 0) {
      const newTableData = [...pastTableData];
      const index = pastTableData.length - 1;
      if (pastTableData[index]?.locationVerificationStatus === 'Verified') {
        newTableData.push({
          ...pastTableData[index],
          locationVerificationStatus: 'UnVerified',
        });
      }
      return newTableData;
    }
    return [];
  };

  const currentSiteTableStatusRowCheck = () => {
    const currentNCRSiteId: any = currentTableData?.site?.ncrSiteId;
    const sortedRows = pastTableData
      .sort((a, b) => {
        return (
          new Date(b.updatedAt).getTime() - new Date(a.updatedAt).getTime()
        );
      })
      .filter((row) => row.site?.ncrSiteId === currentNCRSiteId);
    if (sortedRows.length > 0) {
      const latestRow = sortedRows[0];
      return latestRow.locationVerificationStatus;
    }
    return currentTableData?.locationVerificationStatus || '';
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
        const status = currentSiteTableStatusRowCheck();
        switch (status) {
          case 'Verified':
            color = 'green';
            displayText = 'Verified';
            break;
          case 'AutoMoveComplete':
            color = 'green';
            displayText = 'AutoMoveComplete';
            break;
          case 'UnVerified':
            color = 'volcano';
            displayText = 'UnVerified';
            break;
          default:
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
          record.locationVerificationStatus === 'AutoMoveComplete'
        ) {
          color = 'green';
          displayText = 'AutoMoveComplete';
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
    <div className="py-4 flex flex-col gap-12">
      <div title="Current Site">
        <h4 className="text-lg font-normal">Current Site</h4>
        <Table
          size="middle"
          bordered
          rowHoverable={false}
          columns={columnParams || columns}
          rowKey={(record) => record.id}
          dataSource={[currentTableData]}
          pagination={false}
          loading={isLoading}
          locale={{
            emptyText: <Empty description="No location data" />,
          }}
          className="mt-4"
        />
      </div>
      <div title="Geotag History">
        <h4 className="text-lg font-normal">Geotag History</h4>
        <Table
          size="middle"
          bordered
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
          className="mt-4"
        />
      </div>
    </div>
  );
};

export default MoveHistoryTable;
