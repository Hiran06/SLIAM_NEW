export type ContractType = {
  id?: string;
  contractNbr?: string;
  category: string;
  customer: {
    id: string;
  };
  ncrId: string;
  status: string;
  startDate: string;
  endDate: string;
  createdBy?: string;
  updatedBy?: string;
  createdAt?: string;
  updatedAt?: string;
  active?: true;
};
