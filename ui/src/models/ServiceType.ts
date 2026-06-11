export type ServiceType = {
  id: string;
  serviceNbr: string;
  serviceType: string;
  serviceDescription: string;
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
  contractModifier: string;
  contractNbr: string;
};
