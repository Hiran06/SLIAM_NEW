/* eslint-disable jsx-a11y/no-static-element-interactions */
import React, { useEffect, useState } from 'react';

import { SearchOutlined } from '@ant-design/icons';
import { Button, Input } from 'antd';
import Checkbox, { CheckboxChangeEvent } from 'antd/es/checkbox';
import { FilterDropdownProps } from 'antd/es/table/interface';

import { checkSearchKeyExists } from '../../utils/helpers';
import { type MultiFilters } from '../../utils/types';

const TableCustomerMapColFilters = (
  props: FilterDropdownProps,
  dataIndex: string,
  title: string,
  setMultipleFilters: React.Dispatch<
    React.SetStateAction<MultiFilters[] | null>
  >,
  multipleFilters: MultiFilters[] | null
) => {
  const [searchInput, setSearchInput] = useState('');
  const [blankProductId, setBlankProductId] = useState(false);
  const { close } = props;

  const handleOnChange = () => {
    setMultipleFilters((prevState) => {
      if (searchInput !== '') {
        return prevState
          ? [...prevState, { searchKey: dataIndex, searchValue: searchInput }]
          : [{ searchKey: dataIndex, searchValue: searchInput }];
      }
      if (searchInput === '' && prevState) {
        const updatedFilters = prevState?.filter(
          (record) => record.searchKey !== dataIndex
        );
        return updatedFilters.length > 0 ? updatedFilters : null;
      }
      return prevState;
    });
    close();
  };

  useEffect(() => {
    if (multipleFilters && multipleFilters.length > 0) {
      const exist = multipleFilters.findIndex(
        (element) => element.searchKey === dataIndex
      );
      if (exist > -1) {
        setSearchInput('');
      }
      if (exist > -1 && dataIndex === 'productId') {
        setBlankProductId(
          // eslint-disable-next-line no-unneeded-ternary
          multipleFilters[exist].searchValue === 'false' ? true : false
        );
      }
    } else {
      setSearchInput('');
      setBlankProductId(false);
    }

    if (
      multipleFilters &&
      multipleFilters.length > 0 &&
      multipleFilters.findIndex(
        (element) => element.searchKey === 'hasProductId'
      ) === -1
    ) {
      setBlankProductId(false);
    }
  }, [multipleFilters]);

  const onProductIdEmptyChange = (e: CheckboxChangeEvent) => {
    setMultipleFilters((prevState) => {
      return prevState
        ? [...prevState, { searchKey: 'hasProductId', searchValue: 'false' }]
        : [{ searchKey: 'hasProductId', searchValue: 'false' }];
    });
    setBlankProductId(true);
    close();
  };
  return (
    <div style={{ padding: 8 }} onKeyDown={(e) => e.stopPropagation()}>
      {dataIndex === 'productId' && (
        <Checkbox
          checked={blankProductId}
          onChange={onProductIdEmptyChange}
          style={{ padding: 8 }}
          disabled={
            searchInput !== '' ||
            checkSearchKeyExists(dataIndex, multipleFilters as MultiFilters[])
          }
        >
          Show blank PID entries
        </Checkbox>
      )}
      <Input
        placeholder={`Search ${title}`}
        className="my-1 flex"
        allowClear
        prefix={<SearchOutlined />}
        disabled={checkSearchKeyExists(
          dataIndex,
          multipleFilters as MultiFilters[]
        )}
        value={searchInput}
        onChange={(e) => setSearchInput(e.target.value)}
        onKeyUp={(event) => {
          if (event.key === 'Enter') {
            handleOnChange();
          }
        }}
      />
      <Button
        type="primary"
        onClick={() => handleOnChange()}
        size="small"
        style={{ width: '100%' }}
        disabled={checkSearchKeyExists(
          dataIndex,
          multipleFilters as MultiFilters[]
        )}
      >
        Search
      </Button>
    </div>
  );
};

export default TableCustomerMapColFilters;
