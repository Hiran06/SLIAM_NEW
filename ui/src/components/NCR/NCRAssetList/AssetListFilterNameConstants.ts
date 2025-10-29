export const filterMap = new Map([
  ['installedTs', 'Install Date'],
  ['productId', 'ProductID'],
  ['siteName', 'Site Name'],
  ['serialNbr', 'Serial Number'],
  ['serviceTag', 'Service Tag'],
  ['hasServiceTag', 'Service Tag'],
  ['productId', 'Product ID'],
  ['city', 'City'],
  ['entitlement', 'Entitlement'],
  ['address', 'Address'],
  ['state', 'State'],
  ['customerNbr', 'Customer Nbr'],
  ['ncrSiteId', 'Site Number'],
]);

export const filterValue = (searchKey: string, searchValue: string) => {
  if (searchKey === 'hasServiceTag') {
    return searchValue === 'true' ? 'Service Tag' : 'Blank, NULL';
  }
  if (searchKey === 'entitlement') {
    return searchValue === 'true' ? 'Entitled' : 'Not Entitled';
  }
  return searchValue;
};
