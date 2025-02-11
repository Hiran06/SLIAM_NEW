/* import React from 'react';

import { Button, Space } from 'antd';
import ButtonGroup from 'antd/lib/button/button-group';

import { type CustomerMapType } from './customer-map';

type DataFiltersProps = {
  setCustomerMapData: React.Dispatch<React.SetStateAction<CustomerMapType[]>>;
};

const DataFilters = ({ setCustomerMapData }: DataFiltersProps) => {
  const [active, setActive] = React.useState(true);

  const handleActive = () => {
    const activeData = customerMap.filter((data) => data.deletedAt === '');
    setCustomerMapData(activeData);
    setActive(true);
  };

  const handleInActive = () => {
    const inActiveData = customerMap.filter((data) => data.deletedAt);
    setCustomerMapData(inActiveData);
    setActive(false);
  };

  return (
    <Space
      size="middle"
      align="baseline"
      className="pb-4 w-full flex justify-end "
    >
      <ButtonGroup>
        <Button
          type={active ? 'primary' : 'dashed'}
          size="large"
          onClick={() => handleActive()}
          shape="round"
        >
          Active
        </Button>
        <Button
          type={!active ? 'primary' : 'dashed'}
          size="large"
          onClick={() => handleInActive()}
          className="rounded-md"
          shape="round"
        >
          Inactive
        </Button>
      </ButtonGroup>
    </Space>
  );
};

export default DataFilters;
 */
import React from 'react';

const DataFilters = () => {
  return <p>hello world</p>;
};

export default DataFilters;
