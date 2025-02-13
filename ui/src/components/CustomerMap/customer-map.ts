export type CustomerMapType = {
  id: string;
  customerNbr: string;
  assetClass: string;
  productId: string;
  serviceId: {
    id: string;
    serviceNbr: string;
    serviceType: string;
    createdAt: string;
    createdBy: string;
    updatedAt: string;
    updatedBy: string;
    processed: boolean;
  };
  serviceDescription: string;
  annualRate: number;
  coverage: string;
  quoteNbr: string;
  createdBy: string;
  updatedBy: string;
  createdAt: string;
  updatedAt: string;
  isactive: boolean;
  isdeleted: boolean;
  [key: string]: string | boolean | number | object;
};
