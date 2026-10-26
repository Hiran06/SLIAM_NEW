import { axiosPrivate } from '../api/axios';
import { SiteSearchResultType } from '../models/SiteSearchResultType';
import { SiteType } from '../models/SiteType';
import { generateSearchQuery } from '../utils/helpers';
import { MultiFilters } from '../utils/types';

export default class SiteService {
  static async getSites(
    page: number,
    size: number,
    multipleFilters: MultiFilters[] | null,
    customerId?: string,
    sortBy?: string,
    sortOrder?: string
  ) {
    let filters = '';
    if (multipleFilters && multipleFilters.length > 0) {
      filters = generateSearchQuery(multipleFilters);
    }
    return axiosPrivate({
      url: `/sites?customerId=${customerId}${filters ? `&${filters}` : ''}`,
      method: 'GET',
      params: {
        page,
        size,
        sortBy,
        sortOrder,
      },
    });
  }

  static async getSiteById(id: string) {
    return axiosPrivate({
      url: `/sites/${id}`,
      method: 'GET',
    });
  }

  static async searchSites(q: string, assetId: string) {
    return axiosPrivate<SiteSearchResultType[]>({
      url: '/sites/search',
      method: 'GET',
      params: { q, assetId },
    });
  }

  static async createSite(site: SiteType) {
    return axiosPrivate({
      url: `/sites`,
      method: 'POST',
      data: site,
    });
  }

  static async updateSite(site: SiteType) {
    return axiosPrivate({
      url: `/sites/${site.id}`,
      method: 'PUT',
      data: site,
    });
  }
}
