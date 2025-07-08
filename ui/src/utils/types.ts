export type NotificationType = 'success' | 'info' | 'warning' | 'error';

export type UploaderTabs = {
  title: string;
  fileType: string;
};

export type LogsResponse = {
  id: string;
  fileType: string;
  summaryFile: string;
  uploadedAt: string;
  progressStatus: string;
};

export type MultiFilters = {
  searchKey: string;
  searchValue: string;
};
