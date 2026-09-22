import { axiosPrivate } from '../api/axios';
import { type CustomerMapType } from '../models/CustomerMap';
import { generateSearchQuery } from '../utils/helpers';
import { MultiFilters } from '../utils/types';

export default class AuditTrailService {
  static async getAuditLog(
    page: number,
    size: number,
    auditRecord: CustomerMapType,
    multipleFilters?: MultiFilters[] | null
  ) {
    let filters = '';
    if (multipleFilters && multipleFilters.length > 0) {
      filters = generateSearchQuery(multipleFilters);
    }
    return axiosPrivate({
      url: `/audit-log/customer-map?customerNbr=${
        auditRecord?.customerNbr
      }&productId=${auditRecord?.productId}&assetClass=${
        auditRecord?.assetClass
      }&serviceNbr=${auditRecord?.serviceId.serviceNbr}${
        filters ? `&${filters}` : ''
      }`,
      method: 'GET',
      params: {
        page,
        size,
      },
    });
  }
}
