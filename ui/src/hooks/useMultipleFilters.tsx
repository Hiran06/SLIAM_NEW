import React from 'react';

type MultiFilters = {
  searchKey: string;
  searchValue: string;
};

export const useMultipleFilters = () => {
  const [multipleFilters, setMultipleFilters] = React.useState<
    MultiFilters[] | null
  >(null);

  const handleClearSingleFilter = (searchKey: string) => {
    const updatedFilters = multipleFilters?.filter(
      (record) => record.searchKey !== searchKey
    );

    setMultipleFilters(updatedFilters?.length ? updatedFilters : null);
  };

  const handleClearAll = () => {
    setMultipleFilters(null);
  };

  return {
    multipleFilters,
    handleClearSingleFilter,
    handleClearAll,
    setMultipleFilters,
  };
};
