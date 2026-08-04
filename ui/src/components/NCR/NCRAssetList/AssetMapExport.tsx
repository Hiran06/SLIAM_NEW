import React from 'react';

import { Button } from 'antd';

import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { formatDateToDdMmYyyyHhMmSs } from '../../../utils/ConvertDate';
import { generateSearchQuery } from '../../../utils/helpers';
import { MultiFilters } from '../../../utils/types';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

interface AssetMapExportProps {
  multipleFilters: MultiFilters[] | null;
  sortBy: string;
  sortOrder: string;
  totalCount: number;
}

type RequestExportResponse = {
  data: {
    status: string;
    logId: string;
  };
};

type ExportStatusResponse = {
  data: {
    srcCheckSum: string;
    progressStatus: string;
  };
};

const AssetMapExport = ({
  multipleFilters,
  sortBy,
  sortOrder,
  totalCount,
}: AssetMapExportProps) => {
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const { auth } = useAuth();
  const [loading, setLoading] = React.useState(false);
  const [logId, setLogId] = React.useState<string | null>(null);
  const [showCustomerNbrFilterWarning, setShowCustomerNbrFilterWarning] =
    React.useState(false);
  const axiosPrivate = useAxiosPrivate();

  if (localStorage.getItem('customerAssetExportLogId') && !logId) {
    setLogId(localStorage.getItem('customerAssetExportLogId'));
    setLoading(true);
  }

  const requestExport = async () => {
    const isCustomerNbrFilterApplied = multipleFilters?.some(
      (filter) => filter.searchKey === 'customerNbr'
    );
    if (
      !isCustomerNbrFilterApplied &&
      (auth?.roles.includes('ncr-admin') || auth?.roles.includes('ncr-user'))
    ) {
      openNotificationWithIcon(
        'error',
        'Customer Number filter required',
        'CSV export operation requires customer number to be filtered from table view using Customer Nbr column.',
        10
      );
      setShowCustomerNbrFilterWarning(true);
      return;
    }

    try {
      setLoading(true);

      let filters = '';
      if (multipleFilters && multipleFilters.length > 0) {
        filters = generateSearchQuery(multipleFilters);
      }
      const response: RequestExportResponse = await axiosPrivate.get(
        `/assets/export?${filters ? `${filters}` : ''}${
          sortBy ? `&sortBy=${sortBy}` : '&sortBy=updatedAt'
        }${sortOrder ? `&sortOrder=${sortOrder}` : '&sortOrder=desc'}`
      );
      if (response.data.status === 'InProgress') {
        setLoading(true);
        setLogId(response.data.logId);
        localStorage.setItem('customerAssetExportLogId', response.data.logId);
        openNotificationWithIcon(
          'info',
          'CSV export requested',
          'Your CSV export request is being processed. It will download automatically once it is ready.',
          3
        );
      }
      if (showCustomerNbrFilterWarning) setShowCustomerNbrFilterWarning(false);
    } catch (error) {
      openNotificationWithIcon(
        'error',
        'Error requesting CSV export',
        'There was an error requesting the CSV export. Please try again.'
      );
      setLoading(false);
    }
  };

  const downloadCSV = async () => {
    try {
      setLoading(true);
      const response = await axiosPrivate.get(
        `/assets/export/download/${logId}`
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
      openNotificationWithIcon(
        'error',
        'Error downloading CSV',
        'There was an error downloading the CSV file. Please try again.'
      );
    } finally {
      setLoading(false);
      setLogId(null);
      localStorage.removeItem('customerAssetExportLogId');
    }
  };

  const pollExportStatus = async () => {
    try {
      setLoading(true);
      const response: ExportStatusResponse = await axiosPrivate.get(
        `/assets/export/${logId}`
      );
      if (
        !response.data?.srcCheckSum &&
        ['Failed', 'Aborted'].includes(response.data?.progressStatus)
      ) {
        setLoading(false);
        setLogId(null);
        localStorage.removeItem('customerAssetExportLogId');
        return;
      }
      if (response.data?.srcCheckSum) {
        downloadCSV();
      }
    } catch (error) {
      setLoading(false);
      setLogId(null);
      localStorage.removeItem('customerAssetExportLogId');
      openNotificationWithIcon(
        'error',
        'Error checking export status',
        'There was an error checking the export status. Please action a new export request.'
      );
    }
  };

  React.useEffect(() => {
    let interval: ReturnType<typeof setInterval>;
    if (logId) {
      interval = setInterval(() => {
        pollExportStatus();
      }, 3000);
    }
    return () => {
      if (interval) clearInterval(interval);
    };
  }, [logId]);

  return (
    <div className="flex flex-col justify-start align-middle">
      {contextHolder}
      <div className="flex gap-1">
        <Button
          type="primary"
          className="px-4"
          onClick={requestExport}
          loading={loading}
        >
          Export CSV
        </Button>
        <span className="ml-4 text-sm text-ncr-brand-gray-900 self-center">
          {`Total assets: ${totalCount}`}
        </span>
      </div>
      <span className="text-red-600 text-sm">
        {showCustomerNbrFilterWarning &&
          `CSV export operation requires customer number to be filtered from table view using Customer Nbr column.`}
      </span>
    </div>
  );
};

export default AssetMapExport;
