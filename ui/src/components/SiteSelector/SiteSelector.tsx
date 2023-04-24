import React, { useState, useEffect } from 'react';

import useAxiosPrivate from '../../hooks/useAxiosPrivate';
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
  const axiosPrivate = useAxiosPrivate();
  const getSites = async () => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `sites`,
        params: {
          page: 0,
          size: 10,
        },
      }).then((response) => {
        setSites(response.data);
      });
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
  );
};

export default SiteSelector;
