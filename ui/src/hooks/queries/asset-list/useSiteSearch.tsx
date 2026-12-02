import { useQuery } from '@tanstack/react-query';

import SiteService from '../../../APIServices/SiteService';

export const useSiteSearch = (assetId: string, term: string) => {
  return useQuery({
    queryKey: ['site-search', assetId, term],
    queryFn: async () => {
      const response = await SiteService.searchSites(term, assetId);
      return response.data;
    },
    enabled: assetId !== '' && term.length >= 2 && term.length <= 100,
    retry: false,
  });
};
