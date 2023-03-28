import { LatLngTuple } from 'leaflet';

export type samplePinDataObj = {
  address?: string;
  siteId?: string;
  serial?: string;
  coords: LatLngTuple;
  locationStatus: string;
  moveDate?: string;
};
