export interface CancellationRequest {
  assetId: string;
  requesterNote: string;
  actionType: 'CANCEL';
  requester: string;
}
