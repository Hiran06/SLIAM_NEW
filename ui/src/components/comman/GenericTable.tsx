import { ReactNode } from 'react';

import { CloseCircleOutlined } from '@ant-design/icons';
import { Button, Empty, Table } from 'antd';
import type { ColumnsType, TableProps } from 'antd/es/table';

import TableCustomSorter from './TableCustomSorter';

// Re-export for convenience
export { TableCustomSorter };

type MultiFilter = {
  searchKey: string;
  searchValue: string;
};

export interface FilterChipsProps {
  multipleFilters: MultiFilter[] | null;
  onClearFilter: (searchKey: string) => void;
  onClearAll: () => void;
  /** Map a searchKey to a display label. Return undefined to use searchKey as-is. */
  formatLabel?: (searchKey: string) => string | undefined;
  /** Map a filter to its display value. Return undefined to use searchValue as-is. */
  formatValue?: (searchKey: string, searchValue: string) => string | undefined;
}

export interface GenericTableProps<T>
  extends Pick<TableProps<T>, 'locale' | 'className' | 'id' | 'scroll'> {
  // Data
  columns: ColumnsType<T>;
  dataSource: T[] | undefined;
  rowKey: ((record: T) => string) | string;
  totalCount: number;
  loading?: boolean;

  // Pagination (controlled)
  page: number;
  pageSize: number;
  defaultPageSize: number;
  onPageChange: (pagination: any) => void;

  // Sorting (controlled)
  sortBy: string;
  sortOrder: string;
  onSort: (column: string) => void;

  // Filter chips (optional)
  filterChips?: FilterChipsProps;

  // Wrapper
  wrapperClassName?: string;

  // Additional content rendered after the table
  footer?: ReactNode;

  // Popup container selector for dropdowns
  popupContainerSelector?: string;
}

/**
 * Renders the filter chip bar with individual clear and "Clear All" buttons.
 */
export const FilterChipBar = ({
  multipleFilters,
  onClearFilter,
  onClearAll,
  formatLabel,
  formatValue,
}: FilterChipsProps) => {
  if (!multipleFilters || multipleFilters.length === 0) return null;

  return (
    <div className="flex justify-start items-center pt-3 gap-4 h-auto">
      <div className="flex gap-2 justify-start items-center">
        {multipleFilters.map((filter) => {
          const label = formatLabel?.(filter.searchKey) ?? filter.searchKey;
          console.log(filter.searchKey, filter.searchValue);
          const value =
            formatValue?.(filter.searchKey, filter.searchValue) ??
            filter.searchValue;

          return (
            <Button
              type="link"
              key={filter.searchKey}
              className="border border-ncr-brand-dark-teal rounded-lg hover:!border-ncr-brand-dark-teal"
            >
              <span className="capitalize text-xs">{label}:</span>
              <span className="pl-2 capitalize font-semibold">{value}</span>
              <CloseCircleOutlined
                onClick={() => onClearFilter(filter.searchKey)}
              />
            </Button>
          );
        })}
      </div>
      <div className="flex gap-2 self-center">
        {multipleFilters.length > 1 && (
          <Button type="primary" onClick={onClearAll}>
            <span className="capitalize font-semibold text-xs">Clear All</span>
            <CloseCircleOutlined onClick={() => onClearAll()} />
          </Button>
        )}
      </div>
    </div>
  );
};

/**
 * Helper to create a sortable column title element.
 * Use in column definitions to avoid repeating the wrapper boilerplate.
 */
export const sortableTitle = (
  title: string,
  column: string,
  sortBy: string,
  sortOrder: string,
  onSort: (column: string) => void
) => (
  <div
    role="button"
    tabIndex={0}
    onClick={() => onSort(column)}
    onKeyDown={(e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        onSort(column);
      }
    }}
  >
    <TableCustomSorter
      title={title}
      sortOrder={sortOrder}
      column={column}
      sortBy={sortBy}
    />
  </div>
);

const GenericTable = <T extends object>({
  columns,
  dataSource,
  rowKey,
  totalCount,
  loading,
  page,
  pageSize,
  defaultPageSize,
  onPageChange,
  sortBy,
  sortOrder,
  onSort,
  filterChips,
  wrapperClassName,
  footer,
  popupContainerSelector,
  locale,
  className,
  id,
  scroll,
}: GenericTableProps<T>) => {
  return (
    <>
      {filterChips && (
        <FilterChipBar
          multipleFilters={filterChips.multipleFilters}
          onClearFilter={filterChips.onClearFilter}
          onClearAll={filterChips.onClearAll}
          formatLabel={filterChips.formatLabel}
          formatValue={filterChips.formatValue}
        />
      )}
      <div className={wrapperClassName}>
        <Table<T>
          bordered
          rowHoverable={false}
          columns={columns}
          rowKey={rowKey}
          dataSource={dataSource}
          loading={loading}
          onChange={onPageChange}
          locale={locale ?? { emptyText: <Empty description="No data" /> }}
          size="small"
          className={`${className} mt-4`}
          id={id}
          pagination={{
            defaultPageSize,
            current: page + 1,
            pageSize,
            total: totalCount,
            pageSizeOptions: ['20', '50', '100'],
            showSizeChanger: {
              showSearch: false,
            },
            hideOnSinglePage: false,
          }}
          getPopupContainer={
            popupContainerSelector
              ? () =>
                  document.querySelector(popupContainerSelector) as HTMLElement
              : undefined
          }
          scroll={scroll ?? { x: true }}
        />
      </div>
      {footer}
    </>
  );
};

export default GenericTable;
