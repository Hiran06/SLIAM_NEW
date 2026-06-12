import { useCallback, useRef, useState } from 'react';

import { TabsProps } from 'antd';

import CustomerMapTable, { CustomerMapTableRef } from './CustomerMapTable';
import RequireAuth from '../../auth/RequireAuth';
import PersistLogin from '../../auth/PersistLogin';
import { UserRole } from '../../auth/AuthProvider';
import { GenericTabs } from '../comman/GenericTabs';

const CustomerMap = () => {
  const [activeKey, setActiveKey] = useState('active-customer-map');
  const entryCountRef = useRef(0);
  const activeTableRef = useRef<CustomerMapTableRef>(null);
  const inactiveTableRef = useRef<CustomerMapTableRef>(null);

  const handleEntryCountChange = useCallback((count: number) => {
    entryCountRef.current = count;
  }, []);

  const handleTabChange = (key: string) => {
    if (entryCountRef.current > 0) {
      const currentRef =
        activeKey === 'active-customer-map' ? activeTableRef : inactiveTableRef;
      currentRef.current?.showSyncConfirm(() => setActiveKey(key));
    } else {
      setActiveKey(key);
    }
  };

  const items: TabsProps['items'] = [
    {
      label: 'Active',
      key: 'active-customer-map',
      children: (
        <CustomerMapTable
          ref={activeTableRef}
          isdeleted={false}
          key="active-customer-map"
          onEntryCountChange={handleEntryCountChange}
        />
      ),
    },
    {
      label: 'Inactive',
      key: 'deleted-customer-map',
      children: (
        <CustomerMapTable
          ref={inactiveTableRef}
          key="deleted-customer-map"
          isdeleted
          onEntryCountChange={handleEntryCountChange}
        />
      ),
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
          <GenericTabs
            tabs={items}
            activeKey={activeKey}
            defaultActiveKey="active-customer-map"
            onTabChange={handleTabChange}
          />
        </RequireAuth>
      </PersistLogin>
    </>
  );
};

export default CustomerMap;
