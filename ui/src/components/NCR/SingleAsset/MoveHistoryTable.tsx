/* eslint-disable no-prototype-builtins */
/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useState } from 'react';

import {
  Row,
  Col,
  Table,
  TablePaginationConfig,
  Tag,
  Empty,
  Popover,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';

import {
  AssetMoveHistoryType,
  AssetScanInfoType,
} from '../../../models/AssetMoveHistoryType';
import { AssetType } from '../../../models/AssetType';
import { SiteType } from '../../../models/SiteType';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import './MoveHistoryTable.scss';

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
    const latestRow = pastTableData?.[0];
    if (!latestRow || latestRow.site?.ncrSiteId !== currentNCRSiteId) {
      return latestRow?.locationVerificationStatus || '';
    }
    return currentTableData?.locationVerificationStatus || '';
  };

  // Asset payload lacks scanInfo; borrow it from the latest history row at the same site.
  const getCurrentSiteScanInfo = (): AssetScanInfoType[] | undefined => {
    const currentNCRSiteId = currentTableData?.site?.ncrSiteId;
    const latestRow = pastTableData?.[0];
    if (!latestRow || latestRow.site?.ncrSiteId !== currentNCRSiteId) {
      return undefined;
    }
    return latestRow.scanInfo;
  };

  const renderStatusTag = (status?: string) => {
    let color = 'gray';
    let displayText = 'NO STATUS';
    switch (status) {
      case 'Verified':
      case 'AutoMoveComplete':
        color = 'green';
        displayText = status;
        break;
      default:
        color = 'volcano';
        displayText = 'UnVerified';
    }
    return <Tag color={color}>{displayText}</Tag>;
  };

  const getHistoryStatusText = (record: any): string => {
    if (record?.hasOwnProperty('isPreviousSite')) {
      return record?.locationVerificationStatus === 'Verified'
        ? 'Verified'
        : 'UnVerified';
    }
    if (
      record?.locationVerificationStatus === 'Verified' ||
      record?.locationVerificationStatus === 'AutoMoveComplete'
    ) {
      return record.locationVerificationStatus;
    }
    return 'UnVerified';
  };

  type PopoverRow = {
    key: string;
    sr: string;
    task: string;
    closureDate: string;
    coordinates: string;
  };

  const popoverColumns: ColumnsType<PopoverRow> = [
    { title: 'SR#', dataIndex: 'sr', key: 'sr' },
    { title: 'Task#', dataIndex: 'task', key: 'task' },
    { title: 'Date', dataIndex: 'closureDate', key: 'closureDate' },
    { title: 'Coordinates', dataIndex: 'coordinates', key: 'coordinates' },
  ];

  const getPopoverRows = (
    dateLabel: string,
    scanInfo?: AssetScanInfoType[]
  ): PopoverRow[] =>
    (scanInfo || []).map((scan, index) => ({
      key: `${scan.srNumber}-${scan.taskNumber}-${scan.lastScannedTimeStamp}-${index}`,
      sr: scan.srNumber || '',
      task: scan.taskNumber || '',
      closureDate: scan.lastScannedTimeStamp || dateLabel,
      coordinates: [scan.scanLatitude, scan.scanLongitude]
        .filter((coordinate) => coordinate !== null && coordinate !== undefined)
        .join(', '),
    }));

  const renderDate = (dateLabel: string, scanInfo?: AssetScanInfoType[]) => {
    return (
      <Popover
        title="Geotag History"
        content={
          <Table
            className="date-popover-table"
            size="small"
            bordered
            pagination={false}
            columns={popoverColumns}
            dataSource={getPopoverRows(dateLabel, scanInfo)}
            rowKey="key"
            locale={{
              emptyText: (
                <Empty
                  image={Empty.PRESENTED_IMAGE_SIMPLE}
                  imageStyle={{ height: 24 }}
                  description="No information available"
                />
              ),
            }}
          />
        }
        trigger="hover"
        placement="right"
        color="#D1E0D7"
        styles={{
          container: { padding: '14px 18px' },
          title: { padding: '0 0 8px', marginBottom: 8, fontSize: 13 },
        }}
      >
        <span className="date-popover-trigger">{dateLabel}</span>
      </Popover>
    );
  };

  const columns: ColumnsType<any> = [
    {
      title: 'Date',
      dataIndex: 'lastScannedTimeStamp',
      key: 'lastScannedTimeStamp',
      width: '10%',
      render: (text, record) => {
        const dateLabel =
          record?.lastScannedTimeStamp === undefined
            ? record?.updatedAt?.split('T')[0] || ''
            : text?.split('T')[0] || '';
        return renderDate(dateLabel, getCurrentSiteScanInfo());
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
      render: () => renderStatusTag(currentSiteTableStatusRowCheck()),
    },
  ];

  const columnsHistory: ColumnsType<any> = [
    {
      title: 'Date',
      dataIndex: 'lastScannedTimeStamp',
      key: 'lastScannedTimeStamp',
      width: '10%',
      render: (_text, record) => {
        let dateLabel = '';
        if (record?.hasOwnProperty('isPreviousSite')) {
          dateLabel =
            record?.isPreviousSite?.lastScannedTimeStamp === undefined
              ? record?.isPreviousSite?.updatedAt?.split('T')[0] || ''
              : record?.isPreviousSite?.lastScannedTimeStamp?.split('T')[0] ||
                '';
        } else if (record?.lastScannedTimeStamp === undefined) {
          dateLabel = record?.updatedAt?.split('T')[0] || '';
        } else {
          dateLabel = record?.lastScannedTimeStamp?.split('T')[0] || '';
        }
        return renderDate(dateLabel, record?.scanInfo);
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
      render: (_text, record) => renderStatusTag(getHistoryStatusText(record)),
    },
  ];

  return (
    <div className="py-4 flex flex-col gap-12">
      <div>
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
      <div>
        <h4 className="text-lg font-normal">Location History</h4>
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
