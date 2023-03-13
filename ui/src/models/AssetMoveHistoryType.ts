import { samplePinDataObj } from './PinDataType';

export type AssetMoveHistoryType = {
  currentCity: string;
  currentLocation?: samplePinDataObj[];
  reconLocations?: samplePinDataObj[];
  pastLocations?: samplePinDataObj[];
};
