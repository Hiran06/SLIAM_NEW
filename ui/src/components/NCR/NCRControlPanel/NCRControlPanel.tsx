import { useLocation, useNavigate } from 'react-router-dom';

import TabMacRequest from './TabMacRequest';
import TabServiceTag from './TabServiceTag';
import TabSiteName from './TabSiteName';
import { GenericTabs } from '../../comman/GenericTabs';
import PersistLogin from '../../../auth/PersistLogin';
import RequireAuth from '../../../auth/RequireAuth';
import { UserRole } from '../../../auth/AuthProvider';

const items = [
  {
    key: 'service-tag',
    label: 'Service Tag',
    children: <TabServiceTag />,
  },
  {
    key: 'site-name',
    label: 'Site Name',
    children: <TabSiteName />,
  },
  {
    key: 'mac-request',
    label: 'MAC Request',
    children: <TabMacRequest />,
  },
];

const NCRControlPanel = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const currentTab = location.pathname.split('/').pop() || 'service-tag';
  const handleTabChange = (key: string) => {
    navigate(`/ncr/control-panel/${key}`);
  };
  return (
    <>
      <PersistLogin>
        <RequireAuth allowedRoles={[UserRole.admin]}>
          <div className="flex flex-col mb-6 mt-4">
            <h1 className="text-3xl w-auto">Control Panel</h1>
            {/* <p>Explore customers and auto updated assets at a glance.</p> */}
          </div>
          <GenericTabs
            tabs={items}
            activeKey={currentTab}
            onTabChange={handleTabChange}
          />
        </RequireAuth>
      </PersistLogin>
    </>
  );
};

export default NCRControlPanel;
