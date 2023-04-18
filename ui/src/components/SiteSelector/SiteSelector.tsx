import React, { useState, useEffect } from 'react';

import { List, Button } from 'antd';

import SiteService from '../../APIServices/SiteService';
import { SiteType } from '../../models/SiteType';
import ClientSitesTable from '../NCRClient/ClientSitesTable/ClientSitesTable';

// functional component that allows for item to be selected from list and state passed to parent

interface SiteSelectorProps {
  onSiteSelect: (site: string) => void;
  selectedSite: string;
}

const SiteSelector: React.FC<SiteSelectorProps> = ({
  onSiteSelect,
  selectedSite,
}) => {
  const [sites, setSites] = useState([]);

  const getSites = async () => {
    try {
      const response = await SiteService.getSites();
      setSites(response.data);
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    getSites();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <ClientSitesTable
      tableData={sites}
      tableAction={onSiteSelect}
      siteSelector
    />
    // <List>
    //   {sites.map((site: SiteType) => (
    //     <List.Item key={site.id}>
    //       {site.name} - {site.ncrSiteId} - {site.addressLine1} - {site.city} -{' '}
    //       {site.state} - {site.postalCode}
    //       <Button
    //         size="small"
    //         type="primary"
    //         onClick={() => onSiteSelect(site.id)}
    //       >
    //         Select
    //       </Button>
    //     </List.Item>
    //   ))}
    // </List>
  );
};

export default SiteSelector;
