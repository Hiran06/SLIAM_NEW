import { useState } from 'react';

import { SearchOutlined } from '@ant-design/icons';
import { Button, Input, Select } from 'antd';
import { FilterDropdownProps } from 'antd/es/table/interface';

import { ManualUpdateControlPanelField } from '../../../models/ManualUpdateControlPanel';

interface MacRequestColumnFilterProps {
  field: ManualUpdateControlPanelField;
  label: string;
  value: string;
  onApply: (value: string) => void;
  onClose: () => void;
}

export const manualUpdateActionLabels = {
  ADD: 'Add',
  MOVE: 'Move',
  CANCEL: 'Cancel',
  ADD_AND_MOVE: 'Add & Move',
};

const MacRequestColumnFilter = ({
  field,
  label,
  value,
  onApply,
  onClose,
}: MacRequestColumnFilterProps) => {
  const [input, setInput] = useState('');
  const isFilterActive = value !== '';
  return (
    <form
      className="flex flex-col gap-2 p-2 w-60"
      onSubmit={(event) => {
        event.preventDefault();
        onApply(input.trim());
        setInput('');
        onClose();
      }}
    >
      {field === 'actionType' ? (
        <Select
          aria-label={`Filter ${label}`}
          placeholder={label}
          allowClear
          disabled={isFilterActive}
          value={input || undefined}
          onChange={(nextValue) => setInput(nextValue ?? '')}
          options={Object.entries(manualUpdateActionLabels).map(
            ([action, actionLabel]) => ({ value: action, label: actionLabel })
          )}
        />
      ) : (
        <Input
          aria-label={`Filter ${label}`}
          placeholder={`Search ${label}`}
          type="text"
          prefix={<SearchOutlined />}
          allowClear
          disabled={isFilterActive}
          value={input}
          onChange={(event) => setInput(event.target.value)}
        />
      )}
      <Button
        type="primary"
        htmlType="submit"
        size="small"
        disabled={isFilterActive}
      >
        Search
      </Button>
    </form>
  );
};

export const renderMacRequestColumnFilter = (
  { close }: FilterDropdownProps,
  { field, label, value, onApply }: Omit<MacRequestColumnFilterProps, 'onClose'>
) => (
  <MacRequestColumnFilter
    field={field}
    label={label}
    value={value}
    onApply={onApply}
    onClose={close}
  />
);

export default MacRequestColumnFilter;
