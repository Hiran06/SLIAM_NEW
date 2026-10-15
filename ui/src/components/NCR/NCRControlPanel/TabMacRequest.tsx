import { useState } from 'react';

import { SnippetsFilled } from '@ant-design/icons';
import { Button, Empty, Modal, Radio, Tag, Tooltip } from 'antd';
import { ColumnsType } from 'antd/es/table';

import './TabMacRequest.scss';
import {
  manualUpdateActionLabels,
  renderMacRequestColumnFilter,
} from './MacRequestColumnFilter';
import { exportManualUpdateControlPanel } from '../../../APIServices/ManualUpdateRequestService';
import {
  MANUAL_UPDATE_STATUS_FILTERS,
  useManualUpdateControlPanelRows,
  useManualUpdateStatusCounts,
} from '../../../hooks/queries/control-panel/useManualUpdateControlPanel';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import { useTableState } from '../../../hooks/useTableState';
import {
  ManualUpdateControlPanelField,
  ManualUpdateControlPanelRow,
  ManualUpdateStatus,
} from '../../../models/ManualUpdateControlPanel';
import { formatDateToDdMmYyyyHhMmSs } from '../../../utils/ConvertDate';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

const statusColors: Record<
  ManualUpdateStatus,
  { text: string; background: string }
> = {
  Submitted: { text: '#6b7280', background: '#e5e7eb' },
  Reviewing: { text: '#d4b106', background: '#fffbe6' },
  Processing: { text: '#1677ff', background: '#e6f4ff' },
  Completed: { text: '#389e0d', background: '#f6ffed' },
  Canceled: { text: '#f5222d', background: '#fff1f0' },
};

const fields: {
  field: Exclude<keyof ManualUpdateControlPanelRow, 'id'>;
  label: string;
  width: number;
}[] = [
  { field: 'customerNbr', label: 'Customer No.', width: 100 },
  { field: 'customerName', label: 'Customer Name', width: 155 },
  { field: 'productId', label: 'Product ID', width: 100 },
  { field: 'serialNbr', label: 'Serial Number', width: 115 },
  { field: 'serviceTag', label: 'Service Tag', width: 115 },
  { field: 'requester', label: 'Requester', width: 165 },
  { field: 'requestDate', label: 'Request Date', width: 110 },
  { field: 'requesterNote', label: 'Requester Note', width: 80 },
  { field: 'actionType', label: 'Action Type', width: 105 },
  { field: 'currentSiteNbr', label: 'Current Site No.', width: 105 },
  { field: 'newSiteNbr', label: 'New Site No.', width: 100 },
  { field: 'status', label: 'Status', width: 110 },
  { field: 'closeDate', label: 'Close Date', width: 110 },
  { field: 'closeNotes', label: 'Close Notes', width: 80 },
];

const TabMacRequest = () => {
  const tableState = useTableState({
    defaultSortBy: 'requestDate',
    defaultSortOrder: 'desc',
  });
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const { multipleFilters, setMultipleFilters } = useMultipleFilters();
  const [status, setStatus] = useState<ManualUpdateStatus | ''>('');
  const [note, setNote] = useState<{ title: string; text: string } | null>(
    null
  );
  const [exporting, setExporting] = useState(false);
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const query = {
    multipleFilters,
    status,
    sortBy: sortBy as ManualUpdateControlPanelField,
    sortOrder,
  };
  const rows = useManualUpdateControlPanelRows(page, pageSize, query);
  const statusCounts = useManualUpdateStatusCounts(multipleFilters);
  const totalCount = Number(rows.data?.headers['x-total-count']) || 0;

  const applyFilter = (field: string, value: string) => {
    tableState.setPage(0);
    setMultipleFilters((previous) => {
      const next = (previous ?? []).filter(
        (filter) => filter.searchKey !== field
      );
      if (value) next.push({ searchKey: field, searchValue: value });
      return next.length ? next : null;
    });
  };

  const handleSort = (field: string) => {
    tableState.setPage(0);
    tableState.handleSort(field);
  };

  const downloadCsv = async () => {
    setExporting(true);
    try {
      const response = await exportManualUpdateControlPanel(query);
      const url = URL.createObjectURL(response.data);
      try {
        const link = document.createElement('a');
        link.href = url;
        link.download = `MAC Requests ${formatDateToDdMmYyyyHhMmSs(
          new Date()
        )}.csv`;
        document.body.appendChild(link);
        link.click();
        link.remove();
      } finally {
        URL.revokeObjectURL(url);
      }
    } catch {
      openNotificationWithIcon(
        'error',
        'Export failed',
        'Failed to download MAC requests. Please try again.'
      );
    } finally {
      setExporting(false);
    }
  };

  const columns: ColumnsType<ManualUpdateControlPanelRow> = fields.map(
    ({ field, label, width }) => {
      if (field === 'requesterNote' || field === 'closeNotes') {
        return {
          title: label,
          key: field,
          width,
          render: (_, record) => (
            <div className="flex flex-col">
              <Tooltip
                trigger="hover"
                title={
                  record[field] ? 'Click to view notes' : 'No notes available'
                }
                placement="top"
                defaultOpen={false}
              >
                <Button
                  type="link"
                  aria-label={`View ${label.toLowerCase()}`}
                  onClick={() => {
                    if (record[field]) {
                      setNote({ title: label, text: record[field] });
                    }
                  }}
                >
                  <SnippetsFilled className="text-2xl" />
                </Button>
              </Tooltip>
            </div>
          ),
        };
      }

      return {
        title: sortableTitle(label, field, sortBy, sortOrder, handleSort),
        dataIndex: field,
        key: field,
        width,
        filteredValue:
          multipleFilters
            ?.filter((filter) => filter.searchKey === field)
            .map((filter) => filter.searchValue) ?? null,
        ...(field !== 'status' && {
          filterDropdown: (props) =>
            renderMacRequestColumnFilter(props, {
              field,
              label,
              value:
                multipleFilters?.find((filter) => filter.searchKey === field)
                  ?.searchValue ?? '',
              onApply: (value) => applyFilter(field, value),
            }),
        }),
        render: (value: string | null, record) => {
          if (field === 'status' && record.status) {
            return (
              <Tag
                style={{
                  color: statusColors[record.status].text,
                  backgroundColor: statusColors[record.status].background,
                  border: 'none',
                }}
              >
                {record.status}
              </Tag>
            );
          }
          if (field === 'actionType' && record.actionType) {
            return manualUpdateActionLabels[record.actionType] ?? value;
          }
          return (
            <span style={{ overflowWrap: 'anywhere' }}>{value || '-'}</span>
          );
        },
      };
    }
  );

  return (
    <div className="bg-white p-4 min-w-0 overflow-hidden">
      {contextHolder}
      <div className="flex justify-end mb-2 overflow-x-auto">
        <Radio.Group
          aria-label="MAC request status"
          value={status}
          onChange={(event) => {
            tableState.tableRefresh();
            setMultipleFilters(null);
            setStatus(event.target.value);
          }}
          className="flex flex-wrap justify-end gap-y-1"
          size="small"
        >
          {MANUAL_UPDATE_STATUS_FILTERS.map((filter, index) => (
            <Radio.Button
              key={filter || 'all'}
              value={filter}
              style={
                status === filter
                  ? {
                      color: filter ? statusColors[filter].text : '#096dd9',
                      borderColor: filter
                        ? statusColors[filter].text
                        : '#096dd9',
                    }
                  : undefined
              }
            >
              {filter || 'All'}{' '}
              <span
                className="ml-1 text-xs"
                style={{
                  color: filter ? statusColors[filter].text : '#096dd9',
                }}
              >
                (
                {statusCounts[index].isFetching || statusCounts[index].isError
                  ? 0
                  : statusCounts[index].data ?? 0}
                )
              </span>
            </Radio.Button>
          ))}
        </Radio.Group>
      </div>
      <GenericTable<ManualUpdateControlPanelRow>
        className="mac-request-table"
        columns={columns}
        dataSource={rows.isError ? [] : rows.data?.data}
        rowKey={(record) => record.id!}
        totalCount={totalCount}
        loading={rows.isLoading}
        page={page}
        pageSize={pageSize}
        defaultPageSize={defaultPageSize}
        onPageChange={tableState.handlePageChange}
        sortBy={sortBy}
        sortOrder={sortOrder}
        onSort={handleSort}
        scroll={{ x: fields.reduce((sum, field) => sum + field.width, 0) }}
        locale={{
          emptyText: (
            <Empty
              description={
                rows.isError ? 'Requests unavailable' : 'No MAC requests'
              }
            />
          ),
        }}
        filterChips={{
          multipleFilters,
          onClearFilter: (field) => applyFilter(field, ''),
          onClearAll: () => {
            tableState.setPage(0);
            setMultipleFilters(null);
          },
          formatLabel: (field) =>
            fields.find((entry) => entry.field === field)?.label,
          formatValue: (field, value) =>
            field === 'actionType'
              ? manualUpdateActionLabels[
                  value as keyof typeof manualUpdateActionLabels
                ]
              : value,
        }}
        footer={
          totalCount > 0 && !rows.isError ? (
            <Button type="primary" loading={exporting} onClick={downloadCsv}>
              Export CSV
            </Button>
          ) : undefined
        }
      />
      <Modal
        title={note?.title}
        open={note !== null}
        onCancel={() => setNote(null)}
        onOk={() => setNote(null)}
        cancelButtonProps={{ style: { display: 'none' } }}
        destroyOnHidden
      >
        <div className="py-4 whitespace-pre-wrap break-words">{note?.text}</div>
      </Modal>
    </div>
  );
};

export default TabMacRequest;
