import React from 'react';

import { LatLngTuple } from 'leaflet';

export type Customer = {
  id: string;
  customerNo: string;
  customerName: string;
  contactName: string;
  primaryEmail: string;
  primaryPhone: string;
  hqAddressLine1: string;
  hqAddressLine2: string;
  hqState: string;
  hqCity: string;
  hqZip: string;
  hqCountry: string;
  createdAt: string;
  updatedAt: string;
  isactive: boolean;
};

export const customer1: Customer = {
  id: '123456',
  customerNo: '12345678',
  customerName: 'The Bank',
  contactName: 'James Smith',
  primaryEmail: 'james@thebank.com',
  primaryPhone: '(800) 867-5309',
  hqAddressLine1: '100 Broadway',
  hqAddressLine2: 'Unit 2',
  hqState: 'NY',
  hqCity: 'New York',
  hqZip: '10001',
  hqCountry: 'United States of America',
  createdAt: '2023-01-01',
  updatedAt: '2023-02-15',
  isactive: true,
};

export const customer1Locations: LatLngTuple[] = [
  [40.7144073257501, -73.9897572318175],
  [40.7191121215421, -73.9820191941885],
  [40.7285069793247, -73.9838192603131],
  [40.731611213704, -73.9915352108115],
  [40.7565595663465, -73.9795967460771],
  [40.7622592130662, -73.9907657702498],
  [40.7622723316119, -73.9815215215743],
  [40.7675526031791, -73.9802275892386],
  [40.7703745793221, -73.97996926693],
  [40.7703885939374, -73.9862545657374],
];
