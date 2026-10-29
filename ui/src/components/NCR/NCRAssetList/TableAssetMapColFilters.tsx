/* eslint-disable jsx-a11y/no-static-element-interactions */
import React, { useEffect, useState } from 'react';

import { SearchOutlined } from '@ant-design/icons';
import { Button, Checkbox, CheckboxChangeEvent, Input, Radio } from 'antd';
// import Checkbox, { CheckboxChangeEvent } from 'antd/es/checkbox';
import { FilterDropdownProps } from 'antd/es/table/interface';

import { checkSearchKeyExists } from '../../../utils/helpers';
import { EntitlementType, type MultiFilters } from '../../../utils/types';

// NEW: column key for "Pending Customer Requested Update".
// Must match the backend query param: pendingCustomerRequestedUpdate=true|false
const PENDING_REQUEST_KEY = 'pendingCustomerRequestedUpdate';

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
  // NEW: selected radio for the Pending Customer Requested Update column
  const [pendingRequestFilter, setPendingRequestFilter] = useState<string | null>(
      null
    );
  const [blankServiceTag, setBlankServiceTag] = useState(false);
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
    setTimeout(() => {
      close();
    }, 1000);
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
      // NEW: reset the Pending radio when its chip is removed
      if (exist === -1 && dataIndex === PENDING_REQUEST_KEY) {
          setPendingRequestFilter(null);
      }
      if (exist > -1 && dataIndex === 'serviceTag') {
        setBlankServiceTag(
          // eslint-disable-next-line no-unneeded-ternary
          multipleFilters[exist].searchValue === 'false' ? true : false
        );
      }
    } else {
      setSearchInput('');
      setEntitlementFilter(null);
      // NEW: reset the Pending radio on Clear All
      setPendingRequestFilter(null);
      setBlankServiceTag(false);
    }

    if (
      multipleFilters &&
      multipleFilters.length > 0 &&
      multipleFilters.findIndex(
        (element) => element.searchKey === 'hasServiceTag'
      ) === -1
    ) {
      setBlankServiceTag(false);
    }
  }, [multipleFilters]);

  const onServiceTagEmptyChange = (e: CheckboxChangeEvent) => {
    setMultipleFilters((prevState) => {
      return prevState
        ? [...prevState, { searchKey: 'hasServiceTag', searchValue: 'false' }]
        : [{ searchKey: 'hasServiceTag', searchValue: 'false' }];
    });
    setBlankServiceTag(true);
    setTimeout(() => {
      close();
    }, 1000);
  };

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
            setTimeout(() => {
              close();
            }, 1000);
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
            {
              value: EntitlementType.ENTITLED,
              label: EntitlementType.ENTITLED,
            },
            {
              value: EntitlementType.NOT_ENTITLED,
              label: EntitlementType.NOT_ENTITLED,
            },
            {
              value: EntitlementType.REVIEW_ENTITLEMENTS,
              label: EntitlementType.REVIEW_ENTITLEMENTS,
            },
          ]}
        />
          )}
          {/* NEW: True / False radio filter, same pattern as Service Contracts */}
          {dataIndex === PENDING_REQUEST_KEY && (
              <Radio.Group
                  value={pendingRequestFilter}
                  disabled={checkSearchKeyExists(
                      dataIndex,
                      multipleFilters as MultiFilters[]
                  )}
                  onChange={(e) => {
                      setMultipleFilters((prevState) => {
                          return prevState
                              ? [
                                  ...prevState,
                                  { searchKey: PENDING_REQUEST_KEY, searchValue: e.target.value },
                              ]
                              : [{ searchKey: PENDING_REQUEST_KEY, searchValue: e.target.value }];
                      });
                      setPendingRequestFilter(e.target.value);
                      setTimeout(() => {
                          close();
                      }, 1000);
                  }}
                  options={[
                      { value: 'true', label: 'True' },
                      { value: 'false', label: 'False' },
                  ]}
              />
          )}
          {/* CHANGED: search box is not shown for the Pending column */}
      {dataIndex !== 'entitlement' && (
        <>
          {dataIndex === 'serviceTag' && (
            <Checkbox
              checked={blankServiceTag}
              onChange={onServiceTagEmptyChange}
              style={{ padding: 8 }}
              disabled={
                searchInput !== '' ||
                checkSearchKeyExists(
                  dataIndex,
                  multipleFilters as MultiFilters[]
                )
              }
            >
              Show Blank, NULL Service Tag entries
            </Checkbox>
          )}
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
