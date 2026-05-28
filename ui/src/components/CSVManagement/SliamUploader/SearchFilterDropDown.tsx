import React from 'react';

import { CloseCircleOutlined } from '@ant-design/icons';
import { Button, Select, Space } from 'antd';

import { SliamUploaderConstants } from '../../../utils/constants';

type Props = {
  searchField: string;
  searchFieldSub: string;
  setSearchTerms: (e: string) => void;
  setMainSearchTerms: (e: string) => void;
  clearSearchFilter: () => void;
};

const SearchFilterDropDown = ({
  searchField,
  setMainSearchTerms,
  searchFieldSub,
  setSearchTerms,
  clearSearchFilter,
}: Props) => {
  return (
    <Space.Compact>
      <Select
        variant="filled"
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setMainSearchTerms(e)}
        style={{ width: 200 }}
        getPopupContainer={(trigger) => trigger.parentElement}
        className="border-ncr-brand-light-teal text-center"
        options={SliamUploaderConstants.SEARCH_FIELDS?.map((item) => {
          return { value: item.id, label: item.value };
        })}
      />
      {searchField === SliamUploaderConstants.PROGRESS_STATUS && (
        <Select
          variant="filled"
          defaultValue="Select Field"
          placeholder="Select Field"
          value={searchFieldSub}
          onChange={(e) => setSearchTerms(e)}
          style={{ width: 200 }}
          getPopupContainer={(trigger) => trigger.parentElement}
          className="border-ncr-brand-light-teal text-center"
          options={SliamUploaderConstants.STATUS_DROPDOWNS?.map((item) => {
            return { value: item.id, label: item.value };
          })}
        />
      )}
      {searchField === SliamUploaderConstants.FILE_TYPE && (
        <Select
          variant="filled"
          defaultValue="Select Field"
          placeholder="Select Field"
          value={searchFieldSub}
          onChange={(e) => setSearchTerms(e)}
          style={{ width: 200 }}
          getPopupContainer={(trigger) => trigger.parentElement}
          className="border-ncr-brand-light-teal text-center"
          options={SliamUploaderConstants.TYPE_DROPDOWNS?.map((item) => {
            return { value: item.id, label: item.value };
          })}
        />
      )}
      {searchField === SliamUploaderConstants.PROGRESS_STATUS ||
      searchField === SliamUploaderConstants.FILE_TYPE ? (
        <Button
          type="primary"
          className="clear-button"
          onClick={clearSearchFilter}
        >
          Clear Filter
          <CloseCircleOutlined />
        </Button>
      ) : null}
    </Space.Compact>
  );
};

export default SearchFilterDropDown;
