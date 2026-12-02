import { useState } from 'react';

import { Button, Drawer, Form, Input } from 'antd';

import { RightOutlined } from '@ant-design/icons/es/icons/index';
import { useSiteSearch } from '../../../hooks/queries/asset-list/useSiteSearch';
import { AssetEntitlementAction } from '../../../hooks/useAssetEntitlementAction';
import useDebouncedValue from '../../../hooks/useDebouncedValue';
import { SiteSearchResultType } from '../../../models/SiteSearchResultType';

const SITE_SEARCH_INPUT_ID = 'move-destination-site-search';
const SEARCH_DEBOUNCE_MS = 300;
const MIN_SEARCH_LENGTH = 2;
const MAX_SEARCH_LENGTH = 100;

const formatSiteLabel = (site: SiteSearchResultType) =>
  [site.ncrSiteId, site.name].filter(Boolean).join(' - ');

const formatSiteAddress = (site: SiteSearchResultType) =>
  [site.addressLine1, site.addressLine2, site.city, site.state, site.postalCode]
    .filter(Boolean)
    .join(', ');

interface AssetDetailRowProps {
  label: string;
  value: string | null | undefined;
}

const AssetDetailRow = ({ label, value }: AssetDetailRowProps) => (
  <div className="flex justify-between gap-4">
    <p className="shrink-0">{label}</p>
    <p className="min-w-0 break-words text-right">{value || ''}</p>
  </div>
);

interface SiteSearchOptionProps {
  site: SiteSearchResultType;
  disabled: boolean;
  onSelect: (site: SiteSearchResultType) => void;
}

const SiteSearchOption = ({
  site,
  disabled,
  onSelect,
}: SiteSearchOptionProps) => (
  <li>
    <button
      type="button"
      disabled={disabled}
      onClick={() => onSelect(site)}
      className="w-full text-left px-3 py-2 hover:bg-gray-100 disabled:opacity-50"
    >
      <span className="block font-semibold break-words">
        {formatSiteLabel(site)}
      </span>
      <span className="block text-xs break-words">
        {formatSiteAddress(site)}
      </span>
    </button>
  </li>
);

interface DestinationSiteSearchProps {
  assetId: string;
  disabled: boolean;
  onSelect: (site: SiteSearchResultType) => void;
}

const DestinationSiteSearch = ({
  assetId,
  disabled,
  onSelect,
}: DestinationSiteSearchProps) => {
  const [searchText, setSearchText] = useState('');
  const trimmedText = searchText.trim();
  const term = useDebouncedValue(trimmedText, SEARCH_DEBOUNCE_MS);
  const { data: sites, isFetching, isError } = useSiteSearch(assetId, term);
  const hasEnoughText = trimmedText.length >= MIN_SEARCH_LENGTH;

  let statusMessage: string | undefined;
  if (!hasEnoughText) {
    statusMessage = `Type at least ${MIN_SEARCH_LENGTH} characters to search.`;
  } else if (isError) {
    statusMessage = 'Failed to search sites. Please try again.';
  } else if (isFetching || term !== trimmedText) {
    statusMessage = 'Searching...';
  } else if (sites?.length === 0) {
    statusMessage = 'No matching sites found.';
  }

  return (
    <div className="flex flex-col gap-2">
      <Input
        id={SITE_SEARCH_INPUT_ID}
        value={searchText}
        placeholder="Site number, address, city, state or postal code"
        maxLength={MAX_SEARCH_LENGTH}
        disabled={disabled}
        onChange={(event) => setSearchText(event.target.value)}
      />
      {statusMessage && <p className="text-xs">{statusMessage}</p>}
      {hasEnoughText && sites && sites.length > 0 && (
        <ul className="flex flex-col max-h-64 overflow-y-auto border border-gray-200 rounded">
          {sites.map((site) => (
            <SiteSearchOption
              key={site.id ?? site.ncrSiteId}
              site={site}
              disabled={disabled}
              onSelect={onSelect}
            />
          ))}
        </ul>
      )}
    </div>
  );
};

interface AssetMoveActionDrawerProps {
  action: AssetEntitlementAction;
}

const AssetMoveActionDrawer = ({ action }: AssetMoveActionDrawerProps) => {
  const {
    isDrawerOpen,
    currentAsset,
    canSubmit,
    requesterNote,
    noteError,
    setRequesterNote,
    selectedSite,
    selectSite,
    clearSelectedSite,
    isSubmitting,
    closeDrawer,
    submit,
  } = action;
  const noteInputId = 'move-requester-note';
  const siteNumber =
    currentAsset &&
    'ncrSiteId' in currentAsset &&
    typeof currentAsset.ncrSiteId === 'string'
      ? currentAsset.ncrSiteId
      : currentAsset?.site?.ncrSiteId || '';

  return (
    <Drawer
      destroyOnHidden
      keyboard={false}
      title="Move Asset"
      closable={isSubmitting ? false : { 'aria-label': 'Close Button' }}
      mask={{ closable: false }}
      onClose={closeDrawer}
      open={isDrawerOpen}
      styles={{ body: { display: 'flex', flexDirection: 'column' } }}
      size="min(480px, 100vw)"
    >
      {currentAsset && (
        <div className="flex flex-col gap-4 h-full">
          <div className="flex flex-col gap-2">
            <AssetDetailRow
              label="Service Tag"
              value={currentAsset.serviceTag}
            />
            <AssetDetailRow
              label="Serial Number"
              value={currentAsset.serialNbr}
            />
            <AssetDetailRow label="Product ID" value={currentAsset.productId} />
            <AssetDetailRow label="Site Number" value={siteNumber} />
            <AssetDetailRow label="Site Name" value={currentAsset.siteName} />
            <AssetDetailRow
              label="Address"
              value={[
                currentAsset.addressLine1,
                currentAsset.addressLine2,
                currentAsset.city,
                currentAsset.state,
                currentAsset.postalCode,
              ]
                .filter(Boolean)
                .join(', ')}
            />
          </div>
          <Form.Item
            label={<span className="font-semibold">Destination Site</span>}
            htmlFor={SITE_SEARCH_INPUT_ID}
            layout="vertical"
            required
            style={{ margin: 0 }}
          >
            {selectedSite ? (
              <div className="flex justify-between gap-4 items-start">
                <div className="min-w-0 break-words">
                  <p className="font-semibold">
                    {formatSiteLabel(selectedSite)}
                  </p>
                  <p className="text-xs">{formatSiteAddress(selectedSite)}</p>
                </div>
                <Button
                  type="link"
                  disabled={isSubmitting}
                  onClick={clearSelectedSite}
                >
                  Change
                </Button>
              </div>
            ) : (
              <DestinationSiteSearch
                assetId={currentAsset.assetId}
                disabled={isSubmitting}
                onSelect={selectSite}
              />
            )}
          </Form.Item>
          <span>
            Note: <b>If the move requires a Service Tag change</b>, submit a
            separate Service Tag change request. See Help <RightOutlined /> User
            Manual for instructions.
          </span>
          <Form.Item
            label={<span className="font-semibold">Requester Note</span>}
            htmlFor={noteInputId}
            layout="vertical"
            required
            validateStatus={noteError ? 'error' : undefined}
            help={noteError}
            style={{ margin: 0 }}
          >
            <Input.TextArea
              id={noteInputId}
              rows={4}
              value={requesterNote}
              onChange={(event) => setRequesterNote(event.target.value)}
              aria-required="true"
              aria-invalid={Boolean(noteError)}
              disabled={isSubmitting}
            />
          </Form.Item>
          <div className="flex flex-col gap-2 items-center mt-4">
            <div className="flex justify-end gap-3 w-full">
              <Button
                type="primary"
                disabled={!canSubmit}
                loading={isSubmitting}
                onClick={submit}
              >
                Submit
              </Button>
            </div>
          </div>
        </div>
      )}
    </Drawer>
  );
};

export default AssetMoveActionDrawer;
