import { Row, Col, notification } from 'antd';

import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

const NCRCustomers = () => {
  const { contextHolder } = useNotificationWithIcon();

  return (
    <>
      {contextHolder}
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Customers</h1>
        {/* <p>Explore customers and auto updated assets at a glance.</p> */}
      </div>

      <NCRClientTable
        searchFields={[
          { id: 'customerName', value: 'Customer Name' },
          { id: 'customerNbr', value: 'Customer Number' },
        ]}
      />
    </>
  );
};

export default NCRCustomers;
