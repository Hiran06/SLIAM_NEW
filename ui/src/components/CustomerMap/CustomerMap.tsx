import { TabsProps } from 'antd';

import CustomerMapTable from './CustomerMapTable';
import RequireAuth from '../../auth/RequireAuth';
import PersistLogin from '../../auth/PersistLogin';
import { UserRole } from '../../auth/AuthProvider';
import { GenericTabs } from '../comman/GenericTabs';

const CustomerMap = () => {
  const items: TabsProps['items'] = [
    {
      label: 'Active',
      key: 'active-customer-map',
      children: (
        <CustomerMapTable isdeleted={false} key="active-customer-map" />
      ),
    },
    {
      label: 'Inactive',
      key: 'deleted-customer-map',
      children: <CustomerMapTable key="deleted-customer-map" isdeleted />,
    },
  ];

  return (
    <>
      <PersistLogin>
        <RequireAuth allowedRoles={[UserRole.admin]}>
          <div className="flex flex-col mb-6 mt-4">
            <h1 className="text-3xl w-auto">Customer Map</h1>
            {/* <p>Explore customers and auto updated assets at a glance.</p> */}
          </div>
          <GenericTabs tabs={items} defaultActiveKey="active-customer-map" />
        </RequireAuth>
      </PersistLogin>
    </>
  );
};

export default CustomerMap;
