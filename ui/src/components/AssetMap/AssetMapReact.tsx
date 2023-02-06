import React, { useEffect } from 'react';

import L, { LatLngExpression, LatLngLiteral, LatLngTuple } from 'leaflet';
import { MapContainer, TileLayer, Marker, Popup, useMap } from 'react-leaflet';

import 'leaflet/dist/leaflet.css';
import { blueIcon, greenIcon, redIcon } from './PinMarkerIcons';
import { sampleBreakFixData, sampleRedData } from './SampleData';

type Props = {
  redData: LatLngTuple[];
  center: LatLngTuple;
  zoom: number;
};

const AssetMap: React.FunctionComponent<Props> = ({
  redData,
  center,
  zoom,
}) => {
  console.log(center);
  console.log(zoom);
  const ChangeView = () => {
    const map = useMap();
    map.setView(center, zoom);
    return null;
  };
  return (
    <>
      <MapContainer
        center={center}
        zoom={zoom}
        style={{ width: '100%', height: 500 }}
      >
        <ChangeView />
        <TileLayer url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        {redData.map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={redIcon}
            title={redData[index].toString()}
          >
            <Popup>{redData[index].toString()}</Popup>
          </Marker>
        ))}
      </MapContainer>
    </>
  );
};

export default AssetMap;
