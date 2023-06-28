import { AssetType } from './AssetType';
import { CustomerType } from './CustomerType';
import { ServiceType } from './ServiceType';

export type ContractType = {
  id: string;
  contractNbr: string;
  category: string;
  customer: CustomerType;
  assets: AssetType[];
  services: ServiceType[];
  ncrId: string;
  status: string;
  startDate: string;
  endDate: string;
  createdBy: string;
  updatedBy: string;
  createdAt: string;
  updatedAt: string;
  active: true;
  autoUpdated?: boolean;
  contractModifier: string;
};
