export type CustomerMapType = {
  id?: string;
  customerNbr: string;
  assetClass: string;
  productId: string;
  serviceId: {
    id?: string;
    serviceNbr: string;
    serviceType: string;
    serviceDescription: string;
  };
  annualRate: number | string;
  coverage: string;
  quoteNbr: string;
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
  isactive?: boolean;
  isdeleted?: boolean;
  [key: string]: any;
};
