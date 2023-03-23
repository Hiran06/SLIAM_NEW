export type LogType = {
  id: string;
  fileLocation: string;
  srcFile: string;
  summaryFile: string;
  srcCheckSum: string;
  summaryCheckSum: string;
  successCount: number;
  failedCount: number;
  executionTime: number;
  fileType: string;
  uploadedBy: string;
  uploadedAt: string;
};
