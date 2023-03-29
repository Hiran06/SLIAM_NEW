import { CustomerType } from './CustomerType';
import { ServiceType } from './ServiceType';
import { SiteType } from './SiteType';

export type AssetMoveHistoryType = {
  historyStateId: string;
  status: string;
  customer?: CustomerType;
  site?: SiteType;
  softwareKeyId?: string;
  retired?: boolean;
  services?: ServiceType[];
  actionOwner?: string;
  updatedAt?: string;
};
