import { useQuery } from '@tanstack/react-query';

import AuditTrailService from '../../../APIServices/AuditTrailService';
import { type CustomerMapType } from '../../../models/CustomerMap';
import { MultiFilters } from '../../../utils/types';

export const useAuditLog = (
  page: number,
  pageSize: number,
  auditRecord: CustomerMapType,
  multipleFilters?: MultiFilters[] | null
) => {
  return useQuery({
    queryKey: [
      'audit-log-customer-map',
      page,
      pageSize,
      auditRecord,
      multipleFilters,
    ],
    queryFn: () =>
      AuditTrailService.getAuditLog(
        page,
        pageSize,
        auditRecord,
        multipleFilters
      ),
  });
};
