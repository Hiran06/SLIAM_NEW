/* eslint-disable no-nested-ternary */
import { useEffect, useState } from 'react';

import { CloseCircleOutlined, SnippetsFilled } from '@ant-design/icons';
import { useQueryClient } from '@tanstack/react-query';
import { Button, Modal, notification, Tag, Tooltip } from 'antd';
import { ColumnsType } from 'antd/es/table';

import ControlPanelStatusFilter from './ControlPanelStatusFilter';
import { filterMapSiteName, statusFilterMap } from './FilterNameConstants';
import SiteNameExport from './SiteNamExport';
import TableSiteNameColFilter from './TableSiteNameColFilter';
import { useSiteNameRows } from '../../../hooks/queries/control-panel/useSiteNameRows';
import { useSiteNameStatusCount } from '../../../hooks/queries/control-panel/useSiteNameStatusCount';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { useTableState } from '../../../hooks/useTableState';
import ControlPanelSiteName from '../../../models/ControlPanelSiteNameType';
import { formatAddressString } from '../../../utils/helpers';
import { StatusCountsType } from '../../../utils/types';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

const TabSiteName = () => {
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
    isLoading: siteNameRowsLoading,
  } = useSiteNameRows(
    page,
    pageSize,
    multipleFilters,
    statusFilter,
    sortBy,
    sortOrder
  );

  const { data: siteNameStatusCount } = useSiteNameStatusCount();

  const clearFilters = () => {
    queryClient.invalidateQueries({ queryKey: ['site-name-rows'] });
    tableState.tableRefresh();
    setMultipleFilters(null);
    siteNameRowsRefetch();
  };

  useEffect(() => {
    clearFilters();
  }, [statusFilter]);

  const handleSort = (column: string) => {
    tableState.handleSort(column);
  };

  const columns: ColumnsType<ControlPanelSiteName> = [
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
        TableSiteNameColFilter(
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
        TableSiteNameColFilter(
          props,
          'customerName',
          'Customer Name',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: sortableTitle('Site ID', 'siteId', sortBy, sortOrder, handleSort),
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
      title: sortableTitle(
        'Address, City, State',
        'address',
        sortBy,
        sortOrder,
        handleSort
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
      title: sortableTitle(
        'Current Site Name',
        'oldSiteName',
        sortBy,
        sortOrder,
        handleSort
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
          <span className="text-xs self-center w-3/4 whitespace-pre">
            {record.oldSiteName}
          </span>
        );
      },
    },
    {
      title: sortableTitle(
        'Requested Site Name',
        'newSiteName',
        sortBy,
        sortOrder,
        handleSort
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
          <span className="text-xs self-center w-3/4 whitespace-pre">
            {record.newSiteName}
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
        TableSiteNameColFilter(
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
        TableSiteNameColFilter(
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
        TableSiteNameColFilter(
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
      render: (_, record: ControlPanelSiteName) => (
        <div className="flex flex-col gap-1">
          <Tag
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

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <div className="bg-white p-4 rounded-xl">
      {contextHolder}
      <div className="flex flex-col gap-4">
        <div className="flex justify-end">
          <ControlPanelStatusFilter
            statusFilter={statusFilter}
            setStatusFilter={setStatusFilter}
            statusCount={siteNameStatusCount?.data as StatusCountsType}
          />
        </div>
        <GenericTable<ControlPanelSiteName>
          columns={columns}
          dataSource={siteNameRows?.data}
          rowKey={(record) => record.id!}
          totalCount={Number(siteNameRows?.headers['x-total-count']) || 0}
          loading={siteNameRowsLoading}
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
            formatLabel: (key) => filterMapSiteName.get(key),
            formatValue: (key, value) => {
              if (value === 'PendingSync') return 'Pending Sync';
              if (key === 'recentlyUpdated') return 'Recently Updated';
              return value;
            },
          }}
          footer={
            Number(siteNameRows?.headers['x-total-count']) > 0 ? (
              <SiteNameExport
                multipleFilters={multipleFilters}
                sortBy={sortBy}
                sortOrder={sortOrder}
                status={statusFilter === '' ? undefined : statusFilter}
              />
            ) : undefined
          }
        />
      </div>

      <Modal
        title={<span className="text-2xl font-normal">Notes</span>}
        open={!!siteNameRowNote}
        onCancel={() => setSiteNameRowNote('')}
        onOk={() => setSiteNameRowNote('')}
        cancelButtonProps={{ style: { display: 'none' } }}
        keyboard={false}
        closeIcon={null}
        mask={{ closable: true }}
        destroyOnHidden
      >
        <div className="mt-4 ml-1 mb-20">{siteNameRowNote}</div>
      </Modal>
    </div>
  );
};

export default TabSiteName;
