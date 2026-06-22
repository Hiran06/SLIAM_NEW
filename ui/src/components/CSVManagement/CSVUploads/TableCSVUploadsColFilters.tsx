/* eslint-disable jsx-a11y/no-static-element-interactions */
import React, { useEffect, useState } from 'react';

import { Radio } from 'antd';
import { FilterDropdownProps } from 'antd/es/table/interface';
import { MultiFilters } from '../../../utils/types';
import { checkSearchKeyExists } from '../../../utils/helpers';

const TableCSVUploadsColFilters = (
  props: FilterDropdownProps,
  dataIndex: string,
  setMultipleFilters: React.Dispatch<
    React.SetStateAction<MultiFilters[] | null>
  >,
  multipleFilters: MultiFilters[] | null
) => {
  const [searchInput, setSearchInput] = useState('');

  const { close } = props;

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
    }
  }, [multipleFilters]);

  useEffect(() => {
    if (searchInput !== '') {
      setMultipleFilters((prevState) => {
        return prevState
          ? [...prevState, { searchKey: dataIndex, searchValue: searchInput }]
          : [{ searchKey: dataIndex, searchValue: searchInput }];
      });
    }
    close();
  }, [searchInput]);

  const existingFilterIndex = multipleFilters?.findIndex(
    (element) => element.searchKey === dataIndex
  );

  if (dataIndex === 'fileType') {
    return (
      <div style={{ padding: 8 }} onKeyDown={(e) => e.stopPropagation()}>
        <Radio.Group
          orientation="vertical"
          value={
            existingFilterIndex !== undefined && existingFilterIndex > -1
              ? multipleFilters?.[existingFilterIndex].searchValue
              : searchInput
          }
          onChange={(e) => setSearchInput(e.target.value)}
          options={[
            { value: 'ServiceCoverage', label: 'ServiceCoverage' },
            { value: 'PIDMaster', label: 'PIDMaster' },
            { value: 'ServiceType', label: 'ServiceType' },
            { value: 'AssetClassServiceMap', label: 'AssetClassServiceMap' },
            { value: 'customer_site', label: 'Customer Site' },
            { value: 'asset_ib_extract', label: 'Asset IB Extract' },
            { value: 'service_contract', label: 'Service Contract' },
            { value: 'asset_geotag_scan', label: 'Asset GeoTag Scan' },
            { value: 'auto_rule_job', label: 'Auto Rule Job' },
          ]}
          disabled={checkSearchKeyExists(
            dataIndex,
            multipleFilters as MultiFilters[]
          )}
        />
      </div>
    );
  }
  if (dataIndex === 'progressStatus') {
    return (
      <div style={{ padding: 8 }} onKeyDown={(e) => e.stopPropagation()}>
        <Radio.Group
          orientation="vertical"
          value={
            existingFilterIndex !== undefined && existingFilterIndex > -1
              ? multipleFilters?.[existingFilterIndex].searchValue
              : searchInput
          }
          onChange={(e) => setSearchInput(e.target.value)}
          options={[
            { label: 'Accepted', value: 'FilePersisted' },
            { label: 'In Progress', value: 'InProgress' },
            { label: 'In Queue', value: 'InProcessQueue' },
            { label: 'Completed', value: 'Completed' },
            { label: 'Aborted', value: 'Aborted' },
            { label: 'Failed', value: 'Failed' },
          ]}
          disabled={checkSearchKeyExists(
            dataIndex,
            multipleFilters as MultiFilters[]
          )}
        />
      </div>
    );
  }
};

export default TableCSVUploadsColFilters;
