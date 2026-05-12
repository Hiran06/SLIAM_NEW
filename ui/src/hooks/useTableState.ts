import { useState } from 'react';

import { useUserPreferences } from '../Context/UserPreferencesProvider';

interface UseTableStateOptions {
  defaultSortBy?: string;
  defaultSortOrder?: string;
}

export const useTableState = (options: UseTableStateOptions = {}) => {
  const { defaultSortBy = '', defaultSortOrder = '' } = options;
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  const [sortBy, setSortBy] = useState<string>(defaultSortBy);
  const [sortOrder, setSortOrder] = useState<string>(defaultSortOrder);

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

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
      setSortBy(defaultSortBy);
      setSortOrder(defaultSortBy ? defaultSortOrder : '');
      return;
    }
    if (sortBy !== column) {
      setSortBy(column);
      setSortOrder('desc');
    }
  };

  const handlePageChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  return {
    page,
    setPage,
    pageSize,
    setPageSize,
    defaultPageSize,
    sortBy,
    setSortBy,
    sortOrder,
    setSortOrder,
    tableRefresh,
    handleSort,
    handlePageChange,
  };
};
