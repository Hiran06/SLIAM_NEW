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
import { filterMapServiceTag, statusFilterMap } from './FilterNameConstants';
import ServiceTagExport from './ServicTagExport';
import TableServiceTagColFilter from './TableServiceTagColFilter';
import {
  getAllServiceTagRows,
  getServiceTagStatusCount,
} from '../../../APIServices/ControlPanelServices';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { type ControlPanelServiceTagType } from '../../../models/ControlPanelServiceTagType';
import { NotificationType, StatusCountsType } from '../../../utils/types';
import TableCustomSorter from '../../comman/TableCustomSorter';
import Loader from '../../Loader/Loader';
import { record } from 'zod/v4';

const TabServiceTag = () => {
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

  const [serviceTagRowNote, setServiceTagRowNote] = useState<string>('');

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const {
    data: serviceTagRows,
    refetch: serviceTagRowsRefetch,
    isPending: serviceTagRowsPending,
  } = useQuery({
    queryKey: [
      'service-tag-rows',
      page,
      pageSize,
      multipleFilters,
      statusFilter,
      sortBy,
      sortOrder,
    ],
    queryFn: async () =>
      getAllServiceTagRows(
        page,
        pageSize,
        multipleFilters,
        statusFilter,
        sortBy,
        sortOrder
      ),
  });

  const { data: serviceTagStatusCount } = useQuery({
    queryKey: ['service-tag-status-count'],
    queryFn: async () => getServiceTagStatusCount(),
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
    queryClient.invalidateQueries({ queryKey: ['service-tag-rows'] });
    tableRefresh();
    setMultipleFilters(null);
    serviceTagRowsRefetch();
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

  const columns: ColumnsType<ControlPanelServiceTagType> = [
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
        TableServiceTagColFilter(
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
        TableServiceTagColFilter(
          props,
          'customerName',
          'Customer Name',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('productId')}>
          <TableCustomSorter
            title="Product ID"
            sortOrder={sortOrder}
            column="productId"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'productId',
      key: 'productId',
      filterDropdown: (props) =>
        TableServiceTagColFilter(
          props,
          'productId',
          'Product ID',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('serialNbr')}>
          <TableCustomSorter
            title="Serial Number"
            sortOrder={sortOrder}
            column="serialNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'serialNbr',
      key: 'serialNbr',
      filterDropdown: (props) =>
        TableServiceTagColFilter(
          props,
          'serialNbr',
          'Serial Number',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('oldServiceTag')}
        >
          <TableCustomSorter
            title="Initial Service Tag"
            sortOrder={sortOrder}
            column="oldServiceTag"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'oldServiceTag',
      key: 'oldServiceTag',
      filterDropdown: (props) =>
        TableServiceTagColFilter(
          props,
          'oldServiceTag',
          'Initial Service Tag',
          setMultipleFilters,
          multipleFilters
        ),
      render: (_, record: ControlPanelServiceTagType) => {
        return (
          <span className="text-sm self-center w-3/4 whitespace-pre">
            {record.oldServiceTag}
          </span>
        );
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('newServiceTag')}
        >
          <TableCustomSorter
            title="Requested Service Tag"
            sortOrder={sortOrder}
            column="newServiceTag"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'newServiceTag',
      key: 'newServiceTag',
      filterDropdown: (props) =>
        TableServiceTagColFilter(
          props,
          'newServiceTag',
          'Requested Service Tag',
          setMultipleFilters,
          multipleFilters
        ),
      render: (_, record: ControlPanelServiceTagType) => {
        return (
          <span className="text-sm self-center w-3/4 whitespace-pre">
            {record.newServiceTag}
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
        TableServiceTagColFilter(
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
        TableServiceTagColFilter(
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
        TableServiceTagColFilter(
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
      render: (_, record: ControlPanelServiceTagType) => (
        <div className="flex flex-col">
          <Tag
            bordered
            color={`${
              record.status === 'Completed'
                ? 'green'
                : record.status === 'PendingSync'
                ? 'yellow'
                : record.status === 'AssetDeleted'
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
      render: (_, record: ControlPanelServiceTagType) => (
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
                setServiceTagRowNote(record.note || '');
              }}
            >
              <SnippetsFilled className="text-2xl" />
            </Button>
          </Tooltip>
        </div>
      ),
    },
  ];

  if (serviceTagRowsPending) {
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
                statusCount={serviceTagStatusCount?.data as StatusCountsType}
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
                          {filterMapServiceTag.get(filter.searchKey)}:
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
                dataSource={serviceTagRows?.data}
                onChange={handleChange}
                locale={{
                  emptyText: <Empty description="No data" />,
                }}
                pagination={{
                  defaultPageSize,
                  current: page + 1,
                  pageSize,
                  total: Number(serviceTagRows?.headers['x-total-count']) || 0,
                  pageSizeOptions: ['20', '50', '100'],
                  showSizeChanger: {
                    showSearch: false,
                  },
                  hideOnSinglePage: false,
                }}
                size="small"
              />
              {Number(serviceTagRows?.headers['x-total-count']) > 0 && (
                <div className="mt-3">
                  <ServiceTagExport
                    multipleFilters={multipleFilters}
                    sortBy={sortBy}
                    sortOrder={sortOrder}
                    status={statusFilter === '' ? undefined : statusFilter}
                  />
                </div>
              )}
            </div>
          </div>
        </Card>
      </Col>
      <Modal
        title={<span className="text-base">Notes:</span>}
        open={!!serviceTagRowNote}
        onCancel={() => setServiceTagRowNote('')}
        onOk={() => setServiceTagRowNote('')}
        closeIcon={<CloseCircleOutlined className="text-ncr-brand-dark-teal" />}
        cancelButtonProps={{ style: { display: 'none' } }}
        keyboard={false}
        maskClosable={false}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">{serviceTagRowNote}</div>
      </Modal>
    </>
  );
};

export default TabServiceTag;
