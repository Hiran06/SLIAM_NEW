import React, { useEffect } from 'react';

import L, { LatLngExpression, LatLngLiteral, LatLngTuple } from 'leaflet';
import { MapContainer, TileLayer, Marker, Popup, useMap } from 'react-leaflet';

import 'leaflet/dist/leaflet.css';
import { blueIcon, greenIcon, redIcon } from './PinMarkerIcons';

type Props = {
  redData?: LatLngTuple[];
  blueData?: LatLngTuple[];
  greenData?: LatLngTuple[];
  singleTag?: LatLngTuple[];
};

const AssetMap: React.FunctionComponent<Props> = ({
  redData = [],
  blueData = [],
  greenData = [],
  singleTag = [],
}) => {
  const dataCenter = (data: LatLngTuple[]) => {
    let sLat = 0;
    let sLong = 0;
    for (let i = 0; i < data.length; i += 1) {
      sLat += data[i][0];
      sLong += data[i][1];
    }
    const cLat = sLat / data.length;
    const cLong = sLong / data.length;
    const coords: LatLngTuple = [cLat, cLong];
    return coords;
  };
  const dataZoom = (data: LatLngTuple[]) => {
    const lats: number[] = [];
    const longs: number[] = [];
    for (let i = 0; i < data.length; i += 1) {
      lats.push(data[i][0]);
      longs.push(data[i][1]);
    }
    const absDiffLat = Math.abs(Math.max(...lats) - Math.min(...lats));
    const absDiffLong = Math.abs(Math.max(...longs) - Math.min(...longs));
    const zoomLat = Math.log2(360 / absDiffLat);
    const zoomLong = Math.log2(720 / absDiffLong);

    return Math.min(zoomLat, zoomLong);
  };
  const ChangeView = () => {
    const map = useMap();
    map.setView(
      dataCenter(redData?.concat(blueData, greenData)),
      dataZoom(redData?.concat(blueData, greenData))
    );
    return null;
  };
  return (
    <>
      <MapContainer
        center={dataCenter(redData)}
        zoom={dataZoom(redData)}
        style={{ width: '100%', height: 400 }}
      >
        <ChangeView />
        <TileLayer url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        {singleTag.map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={redIcon}
            title={singleTag[index].toString()}
          >
            <Popup>{singleTag[index].toString()}</Popup>
          </Marker>
        ))}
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
        {blueData.map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={blueIcon}
            title={blueData[index].toString()}
          >
            <Popup>{blueData[index].toString()}</Popup>
          </Marker>
        ))}
        {greenData.map((coord, index) => (
          <Marker
            // eslint-disable-next-line react/no-array-index-key
            key={`landmark-${index}`}
            position={coord}
            icon={greenIcon}
            title={greenData[index].toString()}
          >
            <Popup>{greenData[index].toString()}</Popup>
          </Marker>
        ))}
      </MapContainer>
    </>
  );
};

export default AssetMap;
