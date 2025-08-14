interface ControlPanelSiteName {
  id: string;
  customerNbr: string;
  customerName: string;
  siteId: string;
  addressLine1: string;
  addressLine2: string;
  city: string;
  state: string;
  currentSiteName: string;
  requestedSiteName: string;
  requestedDate: string;
  requester: string;
  completedDate: string;
  status: string;
  recentlyUpdated: boolean;
  note: string;
}

export default ControlPanelSiteName;
