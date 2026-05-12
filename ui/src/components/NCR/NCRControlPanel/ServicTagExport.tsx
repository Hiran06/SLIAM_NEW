import React from 'react';

import { Button } from 'antd';

import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { formatDateToDdMmYyyyHhMmSs } from '../../../utils/ConvertDate';
import { generateSearchQuery } from '../../../utils/helpers';
import { MultiFilters } from '../../../utils/types';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

interface ServiceTagExportProps {
  multipleFilters: MultiFilters[] | null; // Adjust type as needed
  sortBy: string;
  sortOrder: string;
  status?: string; // Optional, if you want to include status in the export
}

const ServiceTagExport = ({
  multipleFilters,
  sortBy,
  sortOrder,
  status,
}: ServiceTagExportProps) => {
  const { openNotificationWithIcon } = useNotificationWithIcon();
  const axiosPrivate = useAxiosPrivate();
  const downloadCSV = async () => {
    try {
      let filters = '';
      if (multipleFilters && multipleFilters.length > 0) {
        filters = generateSearchQuery(multipleFilters);
      }

      // If status is provided, append it to the filters
      if (status !== 'RecentlyUpdated') {
        filters += filters ? `&status=${status}&` : `status=${status}&`;
      } else {
        filters += filters ? `&recentlyUpdated=true&` : `recentlyUpdated=true&`;
      }

      const response = await axiosPrivate.get(
        `/assets/servicetag/control-panel/export?${
          filters ? `${filters}` : ''
        }${sortBy ? `sortBy=${sortBy}` : ''}${
          sortOrder ? `&sortOrder=${sortOrder}` : ''
        }`
      );
      const csvData = await response.data;
      const csvURL = URL.createObjectURL(
        new Blob([csvData], { type: 'text/csv' })
      );
      const link = document.createElement('a');
      link.href = csvURL;
      link.download = `Service Tag Updates ${formatDateToDdMmYyyyHhMmSs(
        new Date()
      )}.csv`;
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);
    } catch (error) {
      openNotificationWithIcon('error', 'Error', 'Failed to download CSV');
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

export default ServiceTagExport;
