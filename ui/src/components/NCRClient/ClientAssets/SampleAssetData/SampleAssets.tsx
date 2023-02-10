import React from 'react';

import { LatLngTuple } from 'leaflet';

export type Asset = {
  id: number;
  itemInstance: string;
  manufacturer: string;
  productId: string;
  serialNumber: string;
  softwareKeyId: string;
  owner: string;
  isRetired: string;
  contractId: string;
  status: string;
  createdAt: string;
  updatedAt: string;
  isActive: boolean;
};

export type AssetMoveHistory = {
  currentCity: string;
  currentLocation?: LatLngTuple[];
  reconLocations?: LatLngTuple[];
  pastLocations?: LatLngTuple[];
};

export const asset1: Asset = {
  id: 1,
  itemInstance: '000001',
  manufacturer: 'NCR',
  productId: '1234-5678-9101',
  serialNumber: 'NYC-12345678',
  softwareKeyId: '123456',
  owner: 'NCR',
  isRetired: 'False',
  contractId: '9876-5432-1111',
  status: 'pending approval',
  createdAt: '2020-01-01',
  updatedAt: '2023-02-01',
  isActive: true,
};

export const asset1MoveHistory: AssetMoveHistory = {
  currentCity: 'New York, NY',
  currentLocation: [[40.7144073257501, -73.9897572318175]],
  reconLocations: [
    [40.7191121215421, -73.9820191941885],
    [40.7285069793247, -73.9838192603131],
  ],
  pastLocations: [
    [40.731611213704, -73.9915352108115],
    [40.7565595663465, -73.9795967460771],
    [40.7622592130662, -73.9907657702498],
    [40.7622723316119, -73.9815215215743],
    [40.7675526031791, -73.9802275892386],
    [40.7703745793221, -73.97996926693],
    [40.7703885939374, -73.9862545657374],
  ],
};

export const asset2: Asset = {
  id: 2,
  itemInstance: '000002',
  manufacturer: 'NCR',
  productId: '9876-5432-1111',
  serialNumber: 'NYC-87654321',
  softwareKeyId: '123456',
  owner: 'NCR',
  isRetired: 'False',
  contractId: '1234-5678-9101',
  status: 'pending approval',
  createdAt: '2022-01-01',
  updatedAt: '2023-02-08',
  isActive: true,
};

export const asset2MoveHistory: AssetMoveHistory = {
  currentCity: 'New York, NY',
  currentLocation: [[40.7381753818673, -73.9844106613691]],
  reconLocations: [
    [40.7296371877748, -73.9893597123307],
    [40.7526149447711, -73.9903233352775],
  ],
  pastLocations: [
    [40.7158588678171, -73.9845881476444],
    [40.7192775513285, -73.9862027082362],
    [40.7237300729641, -73.9825064510883],
    [40.7267427832162, -73.9882498330531],
    [40.7269323741899, -73.9872479663398],
    [40.7340660746127, -73.9880318222707],
    [40.7372791691171, -73.9832749890847],
    [40.7445370078716, -73.9890862568397],
    [40.7452098211019, -73.9794360834835],
    [40.7526798279338, -73.9808734453251],
    [40.7561988384998, -73.9825673864844],
    [40.7582506476682, -73.9836651445365],
    [40.7620810127925, -73.987015674992],
    [40.7639084285532, -73.9884779797195],
    [40.7661535188249, -73.9809761083237],
    [40.7696222273711, -73.9887576313695],
    [40.7714794893527, -73.9800192423814],
  ],
};

export const asset3: Asset = {
  id: 3,
  itemInstance: '000003',
  manufacturer: 'NCR',
  productId: '1029-3948-5867',
  serialNumber: 'ATL-12345678',
  softwareKeyId: '123456',
  owner: 'Bank of America',
  isRetired: 'False',
  contractId: '5665-7483-9201',
  status: 'service change',
  createdAt: '2022-01-01',
  updatedAt: '2023-02-08',
  isActive: true,
};

export const asset3MoveHistory: AssetMoveHistory = {
  currentCity: 'Atlanta, GA',
  currentLocation: [[33.7598811190896, -84.3859281340193]],
  reconLocations: [
    [33.7567564404018, -84.3926859376743],
    [33.756664119927, -84.3976375492168],
  ],
  pastLocations: [
    [33.7463050222191, -84.4018176808048],
    [33.7495987867142, -84.389766044646],
    [33.7518301129067, -84.3768918005259],
    [33.7536301652967, -84.3608921089467],
    [33.75839305623, -84.4023924038298],
    [33.7592395734878, -84.3515646509739],
    [33.7592717294401, -84.3763013111558],
    [33.7598339143734, -84.3476905326057],
    [33.7620496965841, -84.4026694546894],
    [33.7638006961027, -84.3718252190821],
    [33.7655787449238, -84.3850174090567],
    [33.7674970041156, -84.3692223491026],
  ],
};

export const asset4: Asset = {
  id: 4,
  itemInstance: '000004',
  manufacturer: 'NCR',
  productId: '4444-4444-4444',
  serialNumber: 'ATL-4444444',
  softwareKeyId: '123456',
  owner: 'Wells Fargo',
  isRetired: 'False',
  contractId: '1111-1111-1111',
  status: 'approved',
  createdAt: '2022-01-01',
  updatedAt: '2023-02-08',
  isActive: true,
};

export const asset4MoveHistory: AssetMoveHistory = {
  currentCity: 'Atlanta, GA',
  currentLocation: [[33.7625847130083, -84.3694116512303]],
  reconLocations: [
    [33.7528062043255, -84.3872751326253],
    [33.7551345570595, -84.3689537588947],
  ],
  pastLocations: [
    [33.7459366209089, -84.3689994695463],
    [33.7489435782255, -84.3699811373753],
    [33.751283157945, -84.3714384668315],
    [33.7584688340411, -84.3581695665831],
    [33.7605622923299, -84.3924324190779],
    [33.7649218664751, -84.3771325794094],
    [33.7667009986929, -84.368621973745],
    [33.7673720572676, -84.3601231409582],
    [33.7684399405481, -84.3877333702348],
  ],
};

export const assetsList: Asset[] = [asset1, asset2, asset3, asset4];
export const assetMoveList: AssetMoveHistory[] = [
  asset1MoveHistory,
  asset2MoveHistory,
  asset3MoveHistory,
  asset4MoveHistory,
];
