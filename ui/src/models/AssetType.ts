export type AssetType = {
  id?: string;
  assetType?: string;
  itemInstance?: string;
  manufacturer?: string;
  productId?: string;
  serialNbr?: string;
  softwareKeyId?: string;
  owner?: string;
  address?: {
    addressLine1?: string | undefined;
    addressLine2?: string | undefined;
    city?: string | undefined;
    state?: string | undefined;
    province?: string | undefined;
    postalCode?: string | undefined;
    country?: string | undefined;
  };
  geotag?: string;
  contract?: string | null;
  status?: string;
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
  active?: boolean;
  isdeleted?: boolean;
  retired?: boolean;
};
