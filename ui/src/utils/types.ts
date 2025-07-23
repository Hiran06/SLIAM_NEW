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

type ServiceTagUpdateRequestType =
  | 'NEW_REQUEST'
  | 'EXISTING_SERVICE_TAG_REQUEST'
  | 'DUPLICATE_SERVICE_TAG_UPDATE_REQUEST';

export interface updateServiceTagType {
  assetId: string;
  newServiceTagValue: string;
  serviceTagUpdateRequestType: ServiceTagUpdateRequestType;
  note: string;
}

export interface serviceTagValidationType {
  message: string;
  serviceTagUpdateRequestType: ServiceTagUpdateRequestType;
}
