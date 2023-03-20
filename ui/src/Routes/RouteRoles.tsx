import React from 'react';

import * as ROUTES from './Routes';
import NCRAssets from '../components/NCR/NCRAssets/NCRAssets';
import NCRClientDashboard from '../components/NCR/NCRClientDashboard/NCRClientDashboard';
import NCRClientInfo from '../components/NCR/NCRClientInfo/NCRClientInfo';
import NCRContracts from '../components/NCR/NCRContracts/NCRContracts';
import NCRCustomers from '../components/NCR/NCRCustomers/NCRCustomers';
import NCRHome from '../components/NCR/NCRHome/NCRHome';
import NCRUserProfile from '../components/NCR/NCRUserProfile/NCRUserProfile';
import NCRUserProfileWrapper from '../components/NCR/NCRUserProfile/NCRUserProfileWrapper';
import SingleAssetNCR from '../components/NCR/SingleAsset/SingleAsset';
import SingleAssetReconciliation from '../components/NCR/SingleAsset/SingleAssetReconciliation';
import ClientAssets from '../components/NCRClient/ClientAssets/ClientAssets';
import SingleAssetClient from '../components/NCRClient/ClientAssets/SingleAssetClient';
import NCRClientContracts from '../components/NCRClient/ClientContracts/ClientContracts';
import ClientContracts from '../components/NCRClient/ClientContracts/ClientContracts';
import ClientInfo from '../components/NCRClient/ClientInfo/ClientInfo';
import ClientSingleSite from '../components/NCRClient/ClientSingleSite/ClientSingleSite';
import ClientSites from '../components/NCRClient/ClientSites/ClientSites';
import ClientUserProfileWrapper from '../components/NCRClient/ClientUserProfile/ClientUserProfileWrapper';
import NCRClientHome from '../components/NCRClient/NCRClientHome/NCRClientHome';
import SingleClientContract from '../components/NCRClient/SingleClientContract/SingleClientContract';
import ContractPendingTasks from '../components/SingleContract/ContractPendingTasks';
import ContractServices from '../components/SingleContract/ContractServices';

export const routeType = {
  ncr: 'NCR',
  ncrClient: 'NCR_Client',
  client: 'Client',
};

type Routes = {
  path: string;
  element: JSX.Element;
  routeType: string;
};

export const NCRRoutes: Routes[] = [
  {
    path: ROUTES.DASHBOARD_NCR,
    element: <NCRHome />,
    routeType: routeType.ncr,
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
    path: ROUTES.CLIENT_PROFILE_INFO,
    element: <NCRClientInfo />,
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
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.ASSETS,
    element: <NCRAssets />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CONTRACTS,
    element: <NCRContracts />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SINGLE_CONTRACT,
    element: <SingleClientContract />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.ASSETS_SINGLE,
    element: <SingleAssetNCR />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.ASSETS_SINGLE_RECON,
    element: <SingleAssetReconciliation />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.USER_PROFILE,
    element: <NCRUserProfileWrapper />,
    routeType: routeType.ncrClient,
  },
];

export const NCRClientRoutes: Routes[] = [
  {
    path: ROUTES.DASHBOARD_NCR_CLIENT,
    element: <NCRClientHome />,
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
    path: ROUTES.CLIENT_INFO,
    element: <ClientInfo />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SINGLE_CLIENT_ASSETS,
    element: <SingleAssetClient />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_USER_PROFILE,
    element: <ClientUserProfileWrapper />,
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
];
