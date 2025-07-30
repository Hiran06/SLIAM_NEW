/* eslint-disable jsx-a11y/no-static-element-interactions */
import React, { useEffect, useState } from 'react';

import { SearchOutlined } from '@ant-design/icons';
import { Button, Input, Radio } from 'antd';
// import Checkbox, { CheckboxChangeEvent } from 'antd/es/checkbox';
import { FilterDropdownProps } from 'antd/es/table/interface';

import { checkSearchKeyExists } from '../../../utils/helpers';
import { type MultiFilters } from '../../../utils/types';

const TableAssetMapColFilters = (
  props: FilterDropdownProps,
  dataIndex: string,
  title: string,
  setMultipleFilters: React.Dispatch<
    React.SetStateAction<MultiFilters[] | null>
  >,
  multipleFilters: MultiFilters[] | null
) => {
  const [searchInput, setSearchInput] = useState('');
  const [entitlementFilter, setEntitlementFilter] = useState<string | null>(
    null
  );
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
      if (exist === -1 && dataIndex === 'entitlement') {
        setEntitlementFilter(null);
      }
    } else {
      setSearchInput('');
      setEntitlementFilter(null);
    }
  }, [multipleFilters]);

  /* const onProductIdEmptyChange = (e: CheckboxChangeEvent) => {
    setMultipleFilters((prevState) => {
      return prevState
        ? [...prevState, { searchKey: 'hasProductId', searchValue: 'false' }]
        : [{ searchKey: 'hasProductId', searchValue: 'false' }];
    });
    setBlankProductId(true);
    close();
  }; */

  return (
    <div
      style={{ padding: 8 }}
      onKeyDown={(e) => e.stopPropagation()}
      className="w-full"
    >
      {dataIndex === 'entitlement' && (
        <Radio.Group
          value={entitlementFilter}
          disabled={
            searchInput !== '' ||
            checkSearchKeyExists(dataIndex, multipleFilters as MultiFilters[])
          }
          onChange={(e) => {
            setMultipleFilters((prevState) => {
              return prevState
                ? [
                    ...prevState,
                    { searchKey: 'entitlement', searchValue: e.target.value },
                  ]
                : [{ searchKey: 'entitlement', searchValue: e.target.value }];
            });
            setEntitlementFilter(e.target.value);

            /* setMultipleFilters((prevState) => {
              if (e.target.value !== null) {
                return prevState
                  ? [
                      ...prevState,
                      { searchKey: 'entitlement', searchValue: e.target.value },
                    ]
                  : [{ searchKey: 'entitlement', searchValue: e.target.value }];
              }
              if (e.target.value === null && prevState) {
                const updatedFilters = prevState?.filter(
                  (record) => record.searchKey !== 'entitlement'
                );
                return updatedFilters.length > 0 ? updatedFilters : null;
              }
              return prevState;
            });
            close(); */
          }}
          options={[
            { value: 'true', label: 'Entitled' },
            { value: 'false', label: 'Not Entitled' },
          ]}
        />
      )}
      {dataIndex !== 'entitlement' && (
        <>
          <Input
            type="text"
            placeholder={`Search ${title}`}
            className="my-1 flex"
            allowClear
            prefix={<SearchOutlined />}
            disabled={checkSearchKeyExists(
              dataIndex,
              multipleFilters as MultiFilters[]
            )}
            value={searchInput}
            onKeyUp={(event) => {
              if (event.key === 'Enter') {
                handleOnChange();
              }
            }}
            onChange={(e) => setSearchInput(e.target.value)}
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
        </>
      )}
    </div>
  );
};

export default TableAssetMapColFilters;
