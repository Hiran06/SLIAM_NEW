export interface ControlPanelServiceTagType {
  id: string;
  customerNbr: string;
  customerName: string;
  productId: string;
  serialNbr: string;
  oldServiceTag: string;
  newServiceTag: string;
  updateRequestTimestamp: string;
  updateRequestedBy: string;
  updateCompleteTimestamp: string;
  recentlyUpdated: boolean;
  status: string;
  note: string;
}

export default ControlPanelServiceTagType;
