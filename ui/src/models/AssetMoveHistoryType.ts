import { CustomerType } from './CustomerType';
import { ServiceType } from './ServiceType';
import { SiteType } from './SiteType';

export type AssetScanInfoType = {
  srNumber?: string | null;
  taskNumber?: string | null;
  scanLatitude?: string | null;
  scanLongitude?: string | null;
  lastScannedTimeStamp?: string | null;
};

export type AssetMoveHistoryType = {
  previousSite?: SiteType;
  historyStateId: string;
  status: string;
  customer?: CustomerType;
  site?: SiteType;
  softwareKeyId?: string;
  retired?: boolean;
  services: [];
  actionOwner?: string;
  updatedAt: string;
  addedServices: [];
  removedServices: [];
  atDestination?: boolean;
  autoMoved: boolean;
  autoUpdated: boolean;
  serviceUpdated: boolean;
  contractUpdated: boolean;
  locationUpdated: boolean;
  ownerUpdated: boolean;
  contracts: [];
  locationVerificationStatus: string;
  lastScannedTimeStamp?: string;
  scanInfo?: AssetScanInfoType[];
};
