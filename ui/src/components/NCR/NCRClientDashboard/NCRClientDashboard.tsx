import { useEffect, useMemo } from 'react';

import { Skeleton } from 'antd';
import './NCRClientDashboard.scss';
import { Outlet, useLocation, useNavigate, useParams } from 'react-router-dom';

import { UserRole } from '../../../auth/AuthProvider';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import { useClient } from '../../../Context/ClientContextProvider';
import * as ROUTES from '../../../Routes/Routes';
import { GenericTabs } from '../../comman/GenericTabs';

const NCRClientDashboard = () => {
  const location = useLocation();
  const navigate = useNavigate();
  const { customerId: urlId } = useParams<{ customerId: string }>();
  const { singleClient, id: customerID, setId, setSingleClient } = useClient();

  const activeKey = useMemo(() => {
    if (location.pathname.includes('assets')) return 'client-assets';
    if (location.pathname.includes('contracts')) return 'client-contracts';
    if (location.pathname.includes('sites')) return 'client-sites';
    return 'client-overview';
  }, [location.pathname]);

  const handleTabChange = (key: string) => {
    const routeMap: Record<string, string> = {
      'client-overview': ROUTES.CLIENT_OVERVIEW,
      'client-assets': ROUTES.CLIENT_PROFILE_ASSETS,
      'client-contracts': ROUTES.CLIENT_PROFILE_CONTRACTS,
      'client-sites': ROUTES.CLIENT_SITES,
    };
    navigate(routeMap[key], { replace: true });
  };

  useEffect(() => {
    if (!customerID && urlId) {
      setId(urlId);
    }
  }, [customerID, urlId]);

  useEffect(() => {
    return () => {
      setId('');
      setSingleClient(undefined);
    };
  }, []);

  /* if (!singleClient) {
    return <Loader location="client-dashboard" />;
  } */

  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.admin, UserRole.ncrUser]}>
        {!singleClient ? (
          <div className="mb-6 mt-4">
            <Skeleton />
          </div>
        ) : (
          <>
            <div className="mb-6 mt-4">
              <h1 className="text-3xl w-auto">
                {singleClient?.customerName} - {singleClient?.customerNbr}
              </h1>
            </div>

            <GenericTabs
              defaultActiveKey="client-overview"
              activeKey={activeKey}
              onTabChange={handleTabChange}
              tabs={[
                {
                  key: 'client-overview',
                  label: 'Client Home',
                  children: <Outlet />,
                },
                {
                  key: 'client-assets',
                  label: 'Client Assets',
                  children: <Outlet />,
                },
                {
                  key: 'client-contracts',
                  label: 'Client Contracts',
                  children: <Outlet />,
                },
                {
                  key: 'client-sites',
                  label: 'Client Sites',
                  children: <Outlet />,
                },
              ]}
            />
          </>
        )}
      </RequireAuth>
    </PersistLogin>
  );
};

export default NCRClientDashboard;
