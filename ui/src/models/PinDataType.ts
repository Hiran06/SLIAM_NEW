import { LatLngTuple } from 'leaflet';

export type samplePinDataObj = {
  address?: string;
  siteId?: string;
  serial?: string;
  id?: string;
  coords: LatLngTuple;
  moveDate?: string;
};
