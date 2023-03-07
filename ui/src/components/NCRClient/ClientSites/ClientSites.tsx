import React, { useEffect, useState } from 'react';

import SiteService from '../../../APIServices/SiteService';
import { SiteType } from '../../../models/SiteType';
import ClientSitesTable from '../ClientSitesTable/ClientSitesTable';

const ClientSites = () => {
  const customerID: string = window.location.pathname.split('/').slice(-2)[0];
  const [siteData, setSiteData] = useState<SiteType[]>();

  useEffect(() => {
    const getSitesByCustomer = async () => {
      try {
        const response = await SiteService.getAllSitesByCustomerID(customerID);
        setSiteData(response.data);
        console.log(response);
      } catch (error: any) {
        console.log(error);
      }
    };

    getSitesByCustomer();
  }, [customerID]);

  return <ClientSitesTable tableData={siteData!} />;
};

export default ClientSites;
