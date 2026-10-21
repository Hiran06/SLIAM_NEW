export const MANUAL_UPDATE_STATUSES = [
  'Submitted',
  'Reviewing',
  'Processing',
  'Completed',
  'Canceled',
] as const;

export type ManualUpdateStatus = (typeof MANUAL_UPDATE_STATUSES)[number];

export interface ManualUpdateStatusCounts {
  submitted: number;
  reviewing: number;
  processing: number;
  completed: number;
  canceled: number;
  all: number;
}

export interface ManualUpdateStatusUpdate {
  id: string;
  status: ManualUpdateStatus;
  closeNotes?: string;
}

export interface ManualUpdateControlPanelRow {
  id: string | null;
  customerNbr: string | null;
  customerName: string | null;
  productId: string | null;
  serialNbr: string | null;
  serviceTag: string | null;
  requester: string | null;
  requestDate: string | null;
  requesterNote: string | null;
  actionType: 'ADD' | 'MOVE' | 'CANCEL' | 'ADD_AND_MOVE' | null;
  currentSiteNbr: string | null;
  newSiteNbr: string | null;
  status: ManualUpdateStatus | null;
  closeDate: string | null;
  closeNotes: string | null;
}

export type ManualUpdateControlPanelField = Exclude<
  keyof ManualUpdateControlPanelRow,
  'id' | 'requesterNote' | 'closeNotes'
>;
