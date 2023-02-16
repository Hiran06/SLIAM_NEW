export type AssetType = {
  id?: string;
  assetType: string;
  itemInstance: string;
  manufacturer: string;
  productId: string;
  serialNbr: string;
  softwareKeyId: string;
  owner: string;
  address: {
    addressLine1: '';
    addressLine2: '';
    city: '';
    state: '';
    province: '';
    postalCode: '';
    country: '';
  };
  geotag: string;
  contract: string;
  status: string;
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
  active: boolean;
  isdeleted?: boolean;
  retired: boolean;
};
