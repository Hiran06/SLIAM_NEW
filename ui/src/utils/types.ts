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

export interface updateServiceTagType {
  assetId: string;
  newServiceTagValue: string;
  note: string;
}

export interface serviceTagValidationType {
  status: number;
  message: string[];
}

export interface updateSiteNameType {
  assetId: string;
  newSiteNameValue: string;
  note: string;
}
export interface siteNameValidationType {
  status: number;
  message: string[];
}

export interface StatusCountsType {
  [key: string]: number;
  All: number;
  Completed: number;
  PendingSync: number;
  RecentlyUpdated: number;
  Overwritten: number;
  AssetDeleted: number;
}

export interface TokenExchangeRequestType {
  code: string;
  codeVerifier: string;
  redirectUri: string;
}

export enum EntitlementType {
  ENTITLED = 'Entitled',
  NOT_ENTITLED = 'Not Entitled',
  REVIEW_ENTITLEMENTS = 'Review Entitlements',
}
