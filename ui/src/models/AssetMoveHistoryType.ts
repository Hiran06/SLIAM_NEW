import { CustomerType } from './CustomerType';
import { ServiceType } from './ServiceType';
import { SiteType } from './SiteType';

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
};
