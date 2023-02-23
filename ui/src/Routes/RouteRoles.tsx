import React from 'react';

import * as ROUTES from './Routes';
import NCRAssets from '../components/NCR/NCRAssets/NCRAssets';
import NCRClientDashboard from '../components/NCR/NCRClientDashboard/NCRClientDashboard';
import ClientSearch from '../components/NCR/NCRClients/NCRClients';
import NCRClients from '../components/NCR/NCRClients/NCRClients';
import NCRContracts from '../components/NCR/NCRContracts/NCRContracts';
import NCRHome from '../components/NCR/NCRHome/NCRHome';
import NCRUserProfile from '../components/NCR/NCRUserProfile/NCRUserProfile';
import NCRClientAssets from '../components/NCRClient/ClientAssets/ClientAssets';
import NCRClientContracts from '../components/NCRClient/ClientContracts/ClientContracts';
import NCRClientInfo from '../components/NCRClient/ClientInfo/ClientInfo';
import NCRClientServices from '../components/NCRClient/ClientServices/ClientServices';
import NCRClientHome from '../components/NCRClient/NCRClientHome/NCRClientHome';
import ContractPendingTasks from '../components/SingleContract/ContractPendingTasks';
import ContractServices from '../components/SingleContract/ContractServices';
import SingleContract from '../components/SingleContract/SingleContract';

export const routeType = {
  ncr: 'NCR',
  ncrClient: 'NCR_Client',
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
    path: ROUTES.CLIENT_SEARCH,
    element: <ClientSearch />,
    routeType: routeType.ncr,
  },
  {
    path: ROUTES.CLIENT_PROFILE,
    element: <NCRClientDashboard />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENTS,
    element: <NCRClients />,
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
    element: <SingleContract />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SINGLE_CONTRACT_PENDING_TASKS,
    element: <ContractPendingTasks />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.SINGLE_CONTRACT_SERVICES,
    element: <ContractServices />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.USER_PROFILE,
    element: <NCRUserProfile />,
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
    element: <NCRClientAssets />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_CONTRACTS,
    element: <NCRClientContracts />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_SERVICES,
    element: <NCRClientServices />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_INFO,
    element: <NCRClientInfo />,
    routeType: routeType.ncrClient,
  },
  {
    path: ROUTES.CLIENT_USER_PROFILE,
    element: <NCRUserProfile />,
    routeType: routeType.ncrClient,
  },
];
