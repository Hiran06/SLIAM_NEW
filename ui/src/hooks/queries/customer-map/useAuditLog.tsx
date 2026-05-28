import { useQuery } from '@tanstack/react-query';

import AuditTrailService from '../../../APIServices/AuditTrailService';
import { type CustomerMapType } from '../../../models/CustomerMap';

export const useAuditLog = (
  page: number,
  pageSize: number,
  auditRecord: CustomerMapType,
  filters?: string
) => {
  return useQuery({
    queryKey: ['audit-log-customer-map', page, pageSize, auditRecord, filters],
    queryFn: () =>
      AuditTrailService.getAuditLog(page, pageSize, auditRecord, filters),
  });
};
