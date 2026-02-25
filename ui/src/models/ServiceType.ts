export type ServiceType = {
  id: string;
  serviceNbr: string;
  serviceCategory: string;
  serviceDesc: string;
  createdBy: string;
  createdAt: string;
  updatedAt: string;
  active: boolean;
  serviceStatus?: string;
  autoUpdate?: boolean;
  added?: boolean;
  removed: boolean;
  recommendedAction: string;
  category: string;
};
