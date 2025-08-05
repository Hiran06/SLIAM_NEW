/* eslint-disable no-nested-ternary */
import React, { useEffect, useState } from 'react';

import { Button, Empty, Tag } from 'antd';
import Table, { ColumnsType } from 'antd/es/table';

import ControlPanelStatusFilter from './ControlPanelStatusFilter';
import ControlPanelSiteName from '../../../models/ControlPanelSiteNameType';

const serviceTagData: ControlPanelSiteName[] = [
  {
    id: '1',
    customerNbr: '12345',
    customerName: 'Example Corp',
    siteId: '42680784',
    address: '123 Main St, Springfield, IL',
    currentSiteName: 'ARVEST BANK',
    requestedSiteName: 'ARVEST BANK #Bentonville',
    requestedDate: '28/05/2025-17:01:13',
    requester: 'John Doe',
    completedDate: '28/05/2025-17:01:13',
    status: 'Completed',
  },
  {
    id: '2',
    customerNbr: '12345',
    customerName: 'Example Corp',
    siteId: '42680784',
    address: '123 Main St, Springfield, IL',
    currentSiteName: 'ARVEST BANK',
    requestedSiteName: 'ARVEST BANK #Bentonville',
    requestedDate: '28/05/2025-17:01:13',
    requester: 'John Doe',
    completedDate: '28/05/2025-17:01:13',
    status: 'Pending Sync',
  },
  {
    id: '3',
    customerNbr: '12345',
    customerName: 'Example Corp',
    siteId: '42680784',
    address: '123 Main St, Springfield, IL',
    currentSiteName: 'ARVEST BANK',
    requestedSiteName: 'ARVEST BANK #Bentonville',
    requestedDate: '28/05/2025-17:01:13',
    requester: 'John Doe',
    completedDate: '28/05/2025-17:01:13',
    status: 'Recently Updated',
  },
  {
    id: '4',
    customerNbr: '12345',
    customerName: 'Example Corp',
    siteId: '42680784',
    address: '123 Main St, Springfield, IL',
    currentSiteName: 'ARVEST BANK',
    requestedSiteName: 'ARVEST BANK #Bentonville',
    requestedDate: '28/05/2025-17:01:13',
    requester: 'John Doe',
    completedDate: '28/05/2025-17:01:13',
    status: 'Overwritten',
  },
];

const TabSiteName = () => {
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(10);
  const [statusFilter, setStatusFilter] = useState<
    '' | 'Completed' | 'PendingSync' | 'RecentlyUpdated' | 'Overwritten'
  >('');

  const filteredRows = () => {
    if (statusFilter === '') {
      return serviceTagData;
    }
    return serviceTagData.filter((row) => row.status === statusFilter);
  };

  const handlePageChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

  useEffect(() => {
    filteredRows();
  }, [statusFilter]);

  const columns: ColumnsType<ControlPanelSiteName> = [
    {
      title: 'Customer No.',
      dataIndex: 'customerNbr',
      key: 'customerNbr',
    },
    {
      title: 'Customer Name',
      dataIndex: 'customerName',
      key: 'customerName',
    },
    {
      title: 'Address, City, State',
      dataIndex: 'address',
      key: 'address',
    },
    {
      title: 'Current Site Name',
      dataIndex: 'currentSiteName',
      key: 'currentSiteName',
    },
    {
      title: 'Requested Site Name',
      dataIndex: 'requestedSiteName',
      key: 'requestedSiteName',
    },
    {
      title: 'Requested Date',
      dataIndex: 'requestedDate',
      key: 'requestedDate',
    },
    {
      title: 'Requester',
      dataIndex: 'requester',
      key: 'requester',
    },
    {
      title: 'Completed Date',
      dataIndex: 'completedDate',
      key: 'completedDate',
    },
    {
      title: `Status`,
      key: `status`,
      dataIndex: `status`,
      render: (_, record: ControlPanelSiteName) => (
        <Tag
          bordered
          color={`${
            record.status === 'Completed'
              ? 'green'
              : record.status === 'Pending Sync'
              ? 'yellow'
              : record.status === 'Recently Updated'
              ? 'orange'
              : ''
          }`}
        >
          {record.status}
        </Tag>
      ),
    },
  ];

  return (
    <div className="flex flex-col gap-4">
      <div className="flex justify-end">
        {/* <ControlPanelStatusFilter
          statusFilter={statusFilter}
          setStatusFilter={setStatusFilter}
          serviceTagRows={serviceTagData}
        /> */}
      </div>
      <div>
        <Table
          columns={columns}
          rowKey={(record) => record.id!}
          dataSource={filteredRows()}
          onChange={handlePageChange}
          locale={{
            emptyText: <Empty description="No data" />,
          }}
          pagination={{
            defaultPageSize: 10,
            current: page + 1,
            pageSize,
            total: filteredRows().length,
            pageSizeOptions: ['10', '20', '50', '100'],
            showSizeChanger: true,
            hideOnSinglePage: false,
          }}
        />
        <Button className="csv-export-button" size="middle" type="primary">
          Export to CSV
        </Button>
      </div>
    </div>
  );
};

export default TabSiteName;
