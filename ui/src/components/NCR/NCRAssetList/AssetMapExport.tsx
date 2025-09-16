import React from 'react';

import { Button } from 'antd';

import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { formatDateToDdMmYyyyHhMmSs } from '../../../utils/ConvertDate';
import { generateSearchQuery } from '../../../utils/helpers';
import { MultiFilters } from '../../../utils/types';

interface AssetMapExportProps {
  multipleFilters: MultiFilters[] | null; // Adjust type as needed
  sortBy: string;
  sortOrder: string;
}

const AssetMapExport = ({
  multipleFilters,
  sortBy,
  sortOrder,
}: AssetMapExportProps) => {
  const axiosPrivate = useAxiosPrivate();
  const downloadCSV = async () => {
    try {
      let filters = '';
      if (multipleFilters && multipleFilters.length > 0) {
        filters = generateSearchQuery(multipleFilters);
      }

      const response = await axiosPrivate.get(
        `/assets/export?${filters ? `${filters}` : ''}${
          sortBy ? `sortBy=${sortBy}` : ''
        }${sortOrder ? `&sortOrder=${sortOrder}` : ''}`
      );
      const csvData = await response.data;
      const csvURL = URL.createObjectURL(
        new Blob([csvData], { type: 'text/csv' })
      );
      const link = document.createElement('a');
      link.href = csvURL;
      link.download = `Asset List ${formatDateToDdMmYyyyHhMmSs(
        new Date()
      )}.csv`;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
    } catch (error) {
      console.error('Error downloading CSV:', error);
    }
  };
  return (
    <div>
      <Button type="primary" className="px-4" onClick={downloadCSV}>
        Export CSV
      </Button>
    </div>
  );
};

export default AssetMapExport;
