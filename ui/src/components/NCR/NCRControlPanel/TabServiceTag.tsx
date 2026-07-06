/* eslint-disable no-nested-ternary */
import { useEffect, useState } from 'react';

import { CloseCircleOutlined, SnippetsFilled } from '@ant-design/icons';
import { useQueryClient } from '@tanstack/react-query';
import { Button, Modal, notification, Tag, Tooltip } from 'antd';
import { ColumnsType } from 'antd/es/table';

import ControlPanelStatusFilter from './ControlPanelStatusFilter';
import { filterMapServiceTag, statusFilterMap } from './FilterNameConstants';
import ServiceTagExport from './ServicTagExport';
import TableServiceTagColFilter from './TableServiceTagColFilter';
import { useServiceTagRows } from '../../../hooks/queries/control-panel/useServiceTagRows';
import { useServiceTagStatusCount } from '../../../hooks/queries/control-panel/useServiceTagStatusCount';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { useTableState } from '../../../hooks/useTableState';
import { type ControlPanelServiceTagType } from '../../../models/ControlPanelServiceTagType';
import { StatusCountsType } from '../../../utils/types';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

const TabServiceTag = () => {
  const [, contextHolder] = notification.useNotification();

  const queryClient = useQueryClient();
  const tableState = useTableState({
    defaultSortBy: 'updateRequestTimestamp',
    defaultSortOrder: 'desc',
  });
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const [statusFilter, setStatusFilter] = useState<
    | ''
    | 'Completed'
    | 'PendingSync'
    | 'RecentlyUpdated'
    | 'Overwritten'
    | 'AssetDeleted'
    | 'SiteDeleted'
  >('');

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
    isLoading: serviceTagRowsLoading,
  } = useServiceTagRows(
    page,
    pageSize,
    multipleFilters,
    statusFilter,
    sortBy,
    sortOrder
  );

  const { data: serviceTagStatusCount } = useServiceTagStatusCount();

  const clearFilters = () => {
    queryClient.invalidateQueries({ queryKey: ['service-tag-rows'] });
    tableState.tableRefresh();
    setMultipleFilters(null);
    serviceTagRowsRefetch();
  };

  useEffect(() => {
    clearFilters();
  }, [statusFilter]);

  const handleSort = (column: string) => {
    tableState.handleSort(column);
  };

  const columns: ColumnsType<ControlPanelServiceTagType> = [
    {
      title: sortableTitle(
        'Customer No.',
        'customerNbr',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Customer Name',
        'customerName',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Product ID',
        'productId',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Serial Number',
        'serialNbr',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Initial Service Tag',
        'oldServiceTag',
        sortBy,
        sortOrder,
        handleSort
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
          <span className="text-xs self-center w-3/4 whitespace-pre">
            {record.oldServiceTag}
          </span>
        );
      },
    },
    {
      title: sortableTitle(
        'Requested Service Tag',
        'newServiceTag',
        sortBy,
        sortOrder,
        handleSort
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
          <span className="text-xs self-center w-3/4 whitespace-pre">
            {record.newServiceTag}
          </span>
        );
      },
    },
    {
      title: sortableTitle(
        'Requested Date',
        'updateRequestTimestamp',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Requester',
        'updateRequestedBy',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Completed Date',
        'updateCompleteTimestamp',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle('Status', 'status', sortBy, sortOrder, handleSort),
      key: `status`,
      dataIndex: `status`,
      render: (_, record: ControlPanelServiceTagType) => (
        <div className="flex flex-col gap-1">
          <Tag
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

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <div className="bg-white p-4 rounded-xl">
      {contextHolder}
      <div className="flex flex-col gap-1">
        <div className="flex justify-end">
          <ControlPanelStatusFilter
            statusFilter={statusFilter}
            setStatusFilter={setStatusFilter}
            statusCount={serviceTagStatusCount?.data as StatusCountsType}
          />
        </div>
        <GenericTable<ControlPanelServiceTagType>
          columns={columns}
          dataSource={serviceTagRows?.data}
          rowKey={(record) => record.id!}
          totalCount={Number(serviceTagRows?.headers['x-total-count']) || 0}
          loading={serviceTagRowsLoading}
          page={page}
          pageSize={pageSize}
          defaultPageSize={defaultPageSize}
          onPageChange={tableState.handlePageChange}
          sortBy={sortBy}
          sortOrder={sortOrder}
          onSort={handleSort}
          filterChips={{
            multipleFilters,
            onClearFilter: handleClearSingleFilter,
            onClearAll: handleClearAll,
            formatLabel: (key) => filterMapServiceTag.get(key),
            formatValue: (key, value) => {
              if (value === 'PendingSync') return 'Pending Sync';
              if (key === 'recentlyUpdated') return 'Recently Updated';
              return value;
            },
          }}
          footer={
            Number(serviceTagRows?.headers['x-total-count']) > 0 ? (
              <div className="mt-3">
                <ServiceTagExport
                  multipleFilters={multipleFilters}
                  sortBy={sortBy}
                  sortOrder={sortOrder}
                  status={statusFilter === '' ? undefined : statusFilter}
                />
              </div>
            ) : undefined
          }
        />
      </div>
      <Modal
        title={<span className="text-2xl font-normal">Notes</span>}
        open={!!serviceTagRowNote}
        onCancel={() => setServiceTagRowNote('')}
        onOk={() => setServiceTagRowNote('')}
        closeIcon={null}
        cancelButtonProps={{ style: { display: 'none' } }}
        keyboard={false}
        mask={{ closable: true }}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">{serviceTagRowNote}</div>
      </Modal>
    </div>
  );
};

export default TabServiceTag;
