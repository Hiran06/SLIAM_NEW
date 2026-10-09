export interface CancellationRequest {
  itemInstance: string;
  requesterNote: string;
  actionType: 'CANCEL';
  requester: string;
}