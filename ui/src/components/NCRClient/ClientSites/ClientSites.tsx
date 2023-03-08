import React, { useEffect, useState } from 'react';

import SiteService from '../../../APIServices/SiteService';
import { useClient } from '../../../Context/ClientContextProvider';
import { SiteType } from '../../../models/SiteType';
import ClientSitesTable from '../ClientSitesTable/ClientSitesTable';

const ClientSites = () => {
  const { singleClient } = useClient();
  const [siteData, setSiteData] = useState<SiteType[]>();

  useEffect(() => {
    const getSitesByCustomer = async () => {
      try {
        const response = await SiteService.getAllSitesByCustomerID(
          singleClient?.id as string
        );
        setSiteData(response.data);
        console.log(response);
      } catch (error: any) {
        console.log(error);
      }
    };

    getSitesByCustomer();
  }, [singleClient?.id]);

  return <ClientSitesTable tableData={siteData!} />;
};

export default ClientSites;
