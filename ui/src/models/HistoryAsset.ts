import { SiteType } from './SiteType';

export type AssetHistoryType = {
  previousSite: SiteType;
  evolvedBy: string;
  historyStateId: string;
  status: string;
  customer: {
    id: string;
    customerNbr: string;
    customerName: string;
    createdBy: string;
    createdAt: string;
    updatedAt: string;
    active: boolean;
    assetCount: number;
    contractCount: number;
    siteCount: number;
    autoMovedAssetCount: number;
    actionRequiredAssetCount: number;
    serviceMismatchAssetCount: number;
  };
  site: {
    id: string;
    ncrSiteId: string;
    customer: {
      id: string;
      customerNbr: string;
      customerName: string;
      createdBy: string;
      active: boolean;
      assetCount: number;
      contractCount: number;
      siteCount: number;
      autoMovedAssetCount: number;
      actionRequiredAssetCount: number;
      serviceMismatchAssetCount: number;
    };
    name: string;
    branchNo: string;
    siteStatus: string;
    addressLine1: string;
    addressLine2: string;
    city: string;
    state: string;
    postalCode: string;
    country: string;
    geotag: string[];
    createdBy: string;
    updatedBy: string;
    createdAt: string;
    updatedAt: string;
    active: boolean;
  };
  actionOwner: {
    commonName: string;
    organisationUnit: string;
    organisation: string;
    locality: string;
    state: string;
    country: string;
    x500Principal: {
      name: string;
      encoded: string;
    };
  };
  updatedAt: string;
  retired: boolean;
  addedServices: string[];
  removedServices: string[];
  atDestination: boolean;
  autoUpdated: boolean;
  autoMoved: boolean;
  locationUpdated: boolean;
  contractUpdated: boolean;
  serviceUpdated: boolean;
  ownerUpdated: boolean;
  services: string[];
};
