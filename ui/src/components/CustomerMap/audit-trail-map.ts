export type AuditTrailType = {
  classId: string;
  productId: string;
  serviceId: string;
  serviceDescription: string;
  annualRate: string;
  coverage: string;
  customerNbr: string;
  quoteNbr: string;
  executionStatus: string;
  uploadedBy: string;
  uploadedAt: string;
  executionSummary: string;
  [key: string]: string;
};
