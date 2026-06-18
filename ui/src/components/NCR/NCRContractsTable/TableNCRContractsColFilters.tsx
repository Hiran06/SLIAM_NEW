/* eslint-disable jsx-a11y/no-static-element-interactions */
import React, { useEffect, useState } from 'react';

import { SearchOutlined } from '@ant-design/icons';
import { Button, Input, Radio, Space } from 'antd';
import Checkbox, { CheckboxChangeEvent } from 'antd/es/checkbox';
import { FilterDropdownProps } from 'antd/es/table/interface';
import { MultiFilters } from '../../../utils/types';
import { checkSearchKeyExists } from '../../../utils/helpers';
import TableClientContractsColFilters from '../../NCRClient/ClientContracts/TableClientContractsColFilters';

const TableNCRContractsColFilters = (
  props: FilterDropdownProps,
  dataIndex: string,
  title: string,
  setMultipleFilters: React.Dispatch<
    React.SetStateAction<MultiFilters[] | null>
  >,
  multipleFilters: MultiFilters[] | null
) => {
  const [searchInput, setSearchInput] = useState('');
  const [statusState, setStatusState] = useState('');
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
    } else {
      setSearchInput('');
      setStatusState('');
    }
  }, [multipleFilters]);

  useEffect(() => {
    if (dataIndex === 'status' && statusState !== '') {
      setMultipleFilters((prevState) => {
        return prevState
          ? [...prevState, { searchKey: 'status', searchValue: statusState }]
          : [{ searchKey: 'status', searchValue: statusState }];
      });
    }
    close();
  }, [statusState]);

  if (dataIndex === 'status') {
    return (
      <div style={{ padding: 8 }} onKeyDown={(e) => e.stopPropagation()}>
        <Radio.Group
          orientation="vertical"
          value={statusState}
          onChange={(e) => setStatusState(e.target.value)}
          options={[
            { value: 'ACTIVE', label: 'Active' },
            { value: 'EXPIRED', label: 'Expired' },
            { value: 'TERMINATED', label: 'Terminated' },
            { value: 'HOLD', label: 'Hold' },
          ]}
          disabled={checkSearchKeyExists(
            dataIndex,
            multipleFilters as MultiFilters[]
          )}
        />
      </div>
    );
  }

  return (
    <div style={{ padding: 8 }} onKeyDown={(e) => e.stopPropagation()}>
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

export default TableNCRContractsColFilters;
