import React from 'react';

import * as ROUTES from './Routes';
import CustomerMap from '../components/CustomerMap/CustomerMap';
import DataManagement from '../components/DataManagement/DataManagement';
import NCRAssetList from '../components/NCR/NCRAssetList/NCRAssetList';
import NCRAssets from '../components/NCR/NCRAssets/NCRAssets';
import NCRClientDashboard from '../components/NCR/NCRClientDashboard/NCRClientDashboard';
import NCRClientHome from '../components/NCR/NCRClientHome/NCRClientHome';
import NCRContracts from '../components/NCR/NCRContracts/NCRContracts';
import NCRControlPanel from '../components/NCR/NCRControlPanel/NCRControlPanel';
import NCRCustomers from '../components/NCR/NCRCustomers/NCRCustomers';
import NCRHome from '../components/NCR/NCRHome/NCRHome';
import NCRUserAssets from '../components/NCR/NCRUser/CustomerAssets/CustomersAssets';
import NCRUserCustomers from '../components/NCR/NCRUser/Customers/Customers';
import SingleAssetNCR from '../components/NCR/SingleAsset/SingleAsset';
import SingleContract from '../components/NCR/SingleContract/SingleContract';
import ClientAssets from '../components/NCRClient/ClientAssets/ClientAssets';
import SingleAssetClient from '../components/NCRClient/ClientAssets/SingleAssetClient';
import ClientContracts from '../components/NCRClient/ClientContracts/ClientContracts';
import ClientHome from '../components/NCRClient/ClientHome/ClientHome';
import ClientSingleSite from '../components/NCRClient/ClientSingleSite/ClientSingleSite';
import ClientSites from '../components/NCRClient/ClientSites/ClientSites';
import SingleClientContract from '../components/NCRClient/SingleClientContract/SingleClientContract';
import NCRClientAssets from '../components/NCRClient/NCRClientAssets';

export const routeType = {
  ncr: 'ncr-admin',
  ncrClient: 'ncr-client',
  client: 'Client',
  ncrUser: 'ncr-user',
};

type Routes = {
  path: string;
  element: React.JSX.Element;
  routeType: string | string[];
};

export const NCRRoutes: Routes[] = [
  {
    path: ROUTES.DASHBOARD_NCR,
    element: <NCRHome />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.CLIENT_PROFILE,
    element: <NCRClientDashboard />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_OVERVIEW,
    element: <NCRClientHome />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_PROFILE_ASSETS,
    element: <ClientAssets />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_PROFILE_ASSETS_SINGLE,
    element: <SingleAssetNCR />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_PROFILE_CONTRACTS,
    element: <ClientContracts />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_PROFILE_CONTRACTS_SINGLE,
    element: <SingleClientContract />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_SITES,
    element: <ClientSites />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CLIENT_SINGLE_SITE,
    element: <ClientSingleSite />,
    routeType: routeType.client,
  },
  {
    path: ROUTES.CUSTOMERS,
    element: <NCRCustomers />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.ASSETS,
    element: <NCRAssets />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.CONTRACTS,
    element: <NCRContracts />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.SINGLE_CONTRACT,
    element: <SingleContract />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.ASSETS_SINGLE,
    element: <SingleAssetNCR />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.USER_PROFILE_DATA_MANAGEMENT,
    element: <DataManagement />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.CUSTOMER_MAP,
    element: <CustomerMap />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.CONTROL_PANEL_SERVICETAG,
    element: <NCRControlPanel />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.CONTROL_PANEL_SITENAME,
    element: <NCRControlPanel />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
  {
    path: ROUTES.CONTROL_PANEL_MAC_REQUEST,
    element: <NCRControlPanel />,
    routeType: [routeType.ncr, routeType.ncrUser],
  },
];

export const NCRClientRoutes: Routes[] = [
  {
    path: ROUTES.ASSETS_SINGLE,
    element: <SingleAssetNCR />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.DASHBOARD_NCR_CLIENT,
    element: <ClientHome />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_ASSETS,
    element: <ClientAssets />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_CONTRACTS,
    element: <ClientContracts />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_CONTRACTS_SINGLE,
    element: <SingleClientContract />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SINGLE_CLIENT_ASSETS,
    element: <SingleAssetClient />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SITES,
    element: <ClientSites />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SINGLE_SITE,
    element: <ClientSingleSite />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.ASSET_LIST,
    element: <NCRClientAssets />,
    routeType: routeType.ncrClient,
  },
];

export const NCRUserRoutes: Routes[] = [
  {
    path: ROUTES.CUSTOMERS,
    element: <NCRUserCustomers />,
    routeType: [routeType.ncrUser],
  },
  {
    path: ROUTES.ASSETS,
    element: <NCRUserAssets key="assets" />,
    routeType: [routeType.ncrUser],
  },
  {
    path: ROUTES.ASSETS_SINGLE,
    element: <SingleAssetNCR />,
    routeType: [routeType.ncrUser],
  },
  {
    path: ROUTES.NCR_USER_CUSTOMERS_ASSETS,
    element: <NCRUserAssets key="customer-assets" />,
    routeType: [routeType.ncrUser],
  },
  /* {
    path: ROUTES.CLIENT_PROFILE_ASSETS,
    element: <ClientAssets />,
    routeType: [routeType.ncrUser],
  },
  {
    path: ROUTES.CLIENT_PROFILE_ASSETS_SINGLE,
    element: <SingleAssetNCR />,
    routeType: [routeType.ncrUser],
  }, */
];
