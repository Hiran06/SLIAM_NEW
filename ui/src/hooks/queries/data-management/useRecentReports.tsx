import { useQuery } from '@tanstack/react-query';
import CSVService from '../../../APIServices/CSVService';

type FileType =
  | 'new_scan_site_report'
  | 'complete_extract,non_mac_complete_extract';

export const useRecentReports = (
  page: number,
  pageSize: number,
  fileType: FileType
) => {
  return useQuery({
    queryKey: ['download-logs', page, pageSize, fileType],
    queryFn: () =>
      CSVService.getDownloadLogs(page, pageSize, `fileType=${fileType}`),
  });
};
