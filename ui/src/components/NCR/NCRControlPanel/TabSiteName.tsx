/* eslint-disable jsx-a11y/click-events-have-key-events */
/* eslint-disable no-nested-ternary */
import React, { useEffect, useState } from 'react';

import { CloseCircleOutlined, SnippetsFilled } from '@ant-design/icons';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Card,
  Col,
  Empty,
  Modal,
  notification,
  Tag,
  Tooltip,
} from 'antd';
import Table, { ColumnsType } from 'antd/es/table';

import ControlPanelStatusFilter from './ControlPanelStatusFilter';
import { filterMapSiteName, statusFilterMap } from './FilterNameConstants';
import SiteNameExport from './SiteNamExport';
import TableSiteNameColFilter from './TableSiteNameColFilter';
import {
  getAllSiteNameRows,
  getSiteNameStatusCount,
} from '../../../APIServices/ControlPanelServices';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import ControlPanelSiteName from '../../../models/ControlPanelSiteNameType';
import { formatAddressString } from '../../../utils/helpers';
import { NotificationType, StatusCountsType } from '../../../utils/types';
import TableCustomSorter from '../../comman/TableCustomSorter';
import Loader from '../../Loader/Loader';

const TabSiteName = () => {
  const [api, contextHolder] = notification.useNotification();
  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
      duration: 20,
    });
  };
  const queryClient = useQueryClient();
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [statusFilter, setStatusFilter] = useState<
    | ''
    | 'Completed'
    | 'PendingSync'
    | 'RecentlyUpdated'
    | 'Overwritten'
    | 'AssetDeleted'
    | 'SiteDeleted'
  >('');

  const [sortBy, setSortBy] = useState<string>('updateRequestTimestamp');
  const [sortOrder, setSortOrder] = useState<string>('desc');

  const [siteNameRowNote, setSiteNameRowNote] = useState<string>('');

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const {
    data: siteNameRows,
    refetch: siteNameRowsRefetch,
    isPending: siteNameRowsPending,
  } = useQuery({
    queryKey: [
      'site-name-rows',
      page,
      pageSize,
      multipleFilters,
      statusFilter,
      sortBy,
      sortOrder,
    ],
    queryFn: async () =>
      getAllSiteNameRows(
        page,
        pageSize,
        multipleFilters,
        statusFilter,
        sortBy,
        sortOrder
      ),
  });

  const { data: siteNameStatusCount } = useQuery({
    queryKey: ['site-name-status-count'],
    queryFn: async () => getSiteNameStatusCount(),
  });

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  const clearFilters = () => {
    queryClient.invalidateQueries({ queryKey: ['site-name-rows'] });
    tableRefresh();
    setMultipleFilters(null);
    siteNameRowsRefetch();
  };

  useEffect(() => {
    clearFilters();
  }, [statusFilter]);

  const handleSort = (column: string) => {
    if (sortBy === column && sortOrder === '') {
      setSortOrder('desc');
      return;
    }
    if (sortBy === column && sortOrder === 'desc') {
      setSortOrder('asc');
      return;
    }
    if (sortBy === column && sortOrder === 'asc') {
      setSortBy('updateRequestTimestamp');
      setSortOrder('desc');
      return;
    }
    if (sortBy !== column) {
      setSortBy(column);
      setSortOrder('desc');
      return;
    }
    if (multipleFilters === null) {
      tableRefresh();
    }
  };

  const columns: ColumnsType<ControlPanelSiteName> = [
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('customerNbr')}
        >
          <TableCustomSorter
            title="Customer No."
            sortOrder={sortOrder}
            column="customerNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'customerNbr',
      key: 'customerNbr',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'customerNbr',
          'Customer No.',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('customerName')}
        >
          <TableCustomSorter
            title="Customer Name"
            sortOrder={sortOrder}
            column="customerName"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'customerName',
      key: 'customerName',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'customerName',
          'Customer Name',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('siteId')}>
          <TableCustomSorter
            title="Site ID"
            sortOrder={sortOrder}
            column="siteId"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'siteId',
      key: 'siteId',
      render: (_, record: ControlPanelSiteName) => {
        return `${record.siteId}`;
      },
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'siteId',
          'Site ID',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('address')}>
          <TableCustomSorter
            title="Address, City, State"
            sortOrder={sortOrder}
            column="address"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'addressLine1',
      key: 'addressLine1',
      render: (_, record: ControlPanelSiteName) => {
        return formatAddressString(
          record.addressLine1,
          record.addressLine2,
          record.city,
          record.state
        );
      },
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'address',
          'Address, City, State',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('oldSiteName')}
        >
          <TableCustomSorter
            title="Current Site Name"
            sortOrder={sortOrder}
            column="oldSiteName"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'oldSiteName',
      key: 'oldSiteName',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'oldSiteName',
          'Current Site Name',
          setMultipleFilters,
          multipleFilters
        ),
      render: (_, record: ControlPanelSiteName) => {
        return (
          <span className="text-sm self-center w-3/4 whitespace-pre">
            {record.oldSiteName}
          </span>
        );
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('newSiteName')}
        >
          <TableCustomSorter
            title="Requested Site Name"
            sortOrder={sortOrder}
            column="newSiteName"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'newSiteName',
      key: 'newSiteName',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'newSiteName',
          'Requested Site Name',
          setMultipleFilters,
          multipleFilters
        ),
      render: (_, record: ControlPanelSiteName) => {
        return (
          <span className="text-sm self-center w-3/4 whitespace-pre">
            {record.newSiteName}
          </span>
        );
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('updateRequestTimestamp')}
        >
          <TableCustomSorter
            title="Requested Date"
            sortOrder={sortOrder}
            column="updateRequestTimestamp"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'updateRequestTimestamp',
      key: 'updateRequestTimestamp',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'updateRequestTimestamp',
          'Requested Date',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('updateRequestedBy')}
        >
          <TableCustomSorter
            title="Requester"
            sortOrder={sortOrder}
            column="updateRequestedBy"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'updateRequestedBy',
      key: 'updateRequestedBy',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'updateRequestedBy',
          'Requester',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('updateCompleteTimestamp')}
        >
          <TableCustomSorter
            title="Completed Date"
            sortOrder={sortOrder}
            column="updateCompleteTimestamp"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'updateCompleteTimestamp',
      key: 'updateCompleteTimestamp',
      filterDropdown: (props) =>
        TableSiteNameColFilter(
          props,
          'updateCompleteTimestamp',
          'Completed Date',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('status')}>
          <TableCustomSorter
            title="Status"
            sortOrder={sortOrder}
            column="status"
            sortBy={sortBy}
          />
        </div>
      ),
      key: `status`,
      dataIndex: `status`,
      render: (_, record: ControlPanelSiteName) => (
        <div className="flex flex-col">
          <Tag
            bordered
            color={`${
              record.status === 'Completed'
                ? 'green'
                : record.status === 'PendingSync'
                ? 'yellow'
                : record.status === 'SiteDeleted'
                ? 'red'
                : ''
            }`}
            style={{ fontSize: '.65rem' }}
          >
            {statusFilterMap.get(record.status)}
          </Tag>
          {record.recentlyUpdated && (
            <Tag color="orange" style={{ fontSize: '.65rem' }}>
              Recently Updated
            </Tag>
          )}
        </div>
      ),
    },
    {
      title: 'Note',
      key: 'actions',
      render: (_, record: ControlPanelSiteName) => (
        <div className="flex flex-col">
          <Tooltip
            trigger="hover"
            title={`${
              !record.note ? `No notes available` : `Click to view notes`
            }`}
            placement="top"
            defaultOpen={false}
          >
            <Button
              type="link"
              onClick={() => {
                setSiteNameRowNote(record.note || '');
              }}
            >
              <SnippetsFilled className="text-2xl" />
            </Button>
          </Tooltip>
        </div>
      ),
    },
  ];

  if (siteNameRowsPending) {
    return (
      <div className="h-[calc(100vh-400px)]">
        <Loader />
      </div>
    );
  }

  return (
    <>
      {contextHolder}
      <Col span={24}>
        <Card className="h-full service-tag-card">
          <div className="flex flex-col gap-4">
            <div className="flex justify-end">
              <ControlPanelStatusFilter
                statusFilter={statusFilter}
                setStatusFilter={setStatusFilter}
                statusCount={siteNameStatusCount?.data as StatusCountsType}
              />
            </div>
            <div className="flex justify-start items-center pt-1 gap-4 h-auto">
              <div className="flex gap-2 justify-start items-center">
                {multipleFilters &&
                  multipleFilters.map((filter) => {
                    return (
                      <Button
                        type="link"
                        key={filter.searchKey}
                        className="border border-ncr-brand-dark-teal rounded-lg hover:border-ncr-brand-dark-teal"
                      >
                        <span className="capitalize text-sm">
                          {filterMapSiteName.get(filter.searchKey)}:
                        </span>
                        <span className="pl-2 capitalize font-semibold">
                          {filter.searchValue === 'PendingSync' &&
                            'Pending Sync'}
                          {filter.searchKey === 'recentlyUpdated' &&
                            'Recently Updated'}
                          {filter.searchKey !== 'recentlyUpdated' &&
                            filter.searchValue !== 'PendingSync' &&
                            filter.searchValue}
                        </span>
                        <CloseCircleOutlined
                          onClick={() =>
                            handleClearSingleFilter(filter.searchKey)
                          }
                        />
                      </Button>
                    );
                  })}
              </div>
              <div className="flex gap-2 self-center">
                {multipleFilters && multipleFilters.length > 1 && (
                  <Button type="primary" onClick={handleClearAll}>
                    <span className="capitalize font-semibold text-xs">
                      Clear All
                    </span>
                    <CloseCircleOutlined onClick={() => handleClearAll()} />
                  </Button>
                )}
              </div>
            </div>
            <div>
              <Table
                rowHoverable={false}
                columns={columns}
                rowKey={(record) => record.id!}
                dataSource={siteNameRows?.data}
                onChange={handleChange}
                locale={{
                  emptyText: <Empty description="No data" />,
                }}
                pagination={{
                  defaultPageSize,
                  current: page + 1,
                  pageSize,
                  total: Number(siteNameRows?.headers['x-total-count']) || 0,
                  pageSizeOptions: ['20', '50', '100'],
                  showSizeChanger: {
                    showSearch: false,
                  },
                  hideOnSinglePage: false,
                }}
              />
              {Number(siteNameRows?.headers['x-total-count']) > 0 && (
                <SiteNameExport
                  multipleFilters={multipleFilters}
                  sortBy={sortBy}
                  sortOrder={sortOrder}
                  status={statusFilter === '' ? undefined : statusFilter}
                />
              )}
            </div>
          </div>
        </Card>
      </Col>
      <Modal
        title={<span className="text-base">Notes:</span>}
        open={!!siteNameRowNote}
        onCancel={() => setSiteNameRowNote('')}
        onOk={() => setSiteNameRowNote('')}
        closeIcon={<CloseCircleOutlined className="text-ncr-brand-dark-teal" />}
        cancelButtonProps={{ style: { display: 'none' } }}
        keyboard={false}
        maskClosable={false}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">{siteNameRowNote}</div>
      </Modal>
    </>
  );
};

export default TabSiteName;
