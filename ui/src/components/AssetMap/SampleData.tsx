import React from 'react';

import { LatLngTuple } from 'leaflet';

import { samplePinDataObj } from '../../models/PinDataType';

export const sampleBreakFixData1: samplePinDataObj[] = [
  {
    address: '130 Wayne St #2, Jersey City, NJ 07302',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.720679750881, -74.0480462437725],
  },
  {
    address: '2300 42nd St, North Bergen, NJ 07047',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7831653243243, -74.0364177647002],
  },
  {
    address: '1500 43rd St, North Bergen, NJ 07047',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7820710413189, -74.031961110552],
  },
  {
    address: 'RXJC+9RW Ridgefield, New Jersey 07047',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.8309947349125, -74.027930309498],
  },
  {
    address: '123 Weehawken Cove, New Jersey 07047',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7567109493948, -74.0272516829075],
  },
  {
    address: '6900 Anpesil Dr, North Bergen, NJ 07047',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.8010895517892, -74.0231570625645],
  },
  {
    address: '12345 East River, New York, NY, 10001',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7813595884116, -73.8816047580234],
  },
  {
    address: '123 Cypress Hills, Brooklyn, NY 11208',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.6924913994002, -73.8744922979777],
  },
  {
    address: 'Flushing, NY 11355',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7464165164441, -73.8196631433224],
  },
  {
    address: '58-79-58-41 197th St, Fresh Meadows, NY 11365',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7439471532555, -73.7790575736326],
  },
  {
    address: '214-20 104th Ave, Queens, NY 11429',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7117992617008, -73.7438229403433],
  },
  {
    address: 'Manhasset Bay, North Hempstead, NY',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.8402700878978, -73.7367391221177],
  },
  {
    address: '123 Winchester Blvd, Queens, NY 11426',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7406360555677, -73.7328217698405],
  },
  {
    address: '53-31-53-21 Concord St, Queens, NY 11020',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7674729478303, -73.7264482010167],
  },
  {
    address: '12345 Fairway Dr, Lake Success, NY 11019',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7685905449951, -73.7138859373308],
  },
  {
    address: '1585 Dutch Broadway, Valley Stream, NY 11580',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.6869629878966, -73.6997975419299],
  },
  {
    address: '145 Stonytown Rd, Plandome, NY 11030',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.8177247498164, -73.6925114939077],
  },
  {
    address: '637 10th Ave, New Hyde Park, NY 11040',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7247706979691, -73.6887187308245],
  },
  {
    address: '403 Lucille Ave, Elmont, NY 11003',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.6975006629643, -73.6852480259283],
  },
  {
    address: '15 Hilltop Dr, Manhasset, NY 11030',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7927778374631, -73.680944343327],
  },
];

export const sampleBreakFixData: LatLngTuple[] = [
  [40.720679750881, -74.0480462437725],
  [40.7831653243243, -74.0364177647002],
  [40.7820710413189, -74.031961110552],
  [40.8309947349125, -74.027930309498],
  [40.7567109493948, -74.0272516829075],
  [40.8010895517892, -74.0231570625645],
  [40.7813595884116, -73.8816047580234],
  [40.6924913994002, -73.8744922979777],
  [40.7464165164441, -73.8196631433224],
  [40.7439471532555, -73.7790575736326],
  [40.7117992617008, -73.7438229403433],
  [40.8402700878978, -73.7367391221177],
  [40.7406360555677, -73.7328217698405],
  [40.7674729478303, -73.7264482010167],
  [40.7685905449951, -73.7138859373308],
  [40.6869629878966, -73.6997975419299],
  [40.8177247498164, -73.6925114939077],
  [40.7247706979691, -73.6887187308245],
  [40.6975006629643, -73.6852480259283],
  [40.7927778374631, -73.680944343327],
];

export const sampleSoftwareUpdateData1: samplePinDataObj[] = [
  {
    address: '5400 Ocean Dr, Avalon, NJ 08202',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.0837465589866, -74.738984243013],
  },
  {
    address: '1326 Atlantic Ave, Atlantic City, NJ 08401',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.36215527122065, -74.42805628744401],
  },
  {
    address: '302 Burley Rd, Marmora, NJ 08223',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.264593760222915, -74.66444844689947],
  },
  {
    address: '28 W 7th St, Barnegat Light, NJ 08006',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.76013938301786, -74.1095209990179],
  },
  {
    address: '364 E Main St, Tuckerton, NJ 08087',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.6095449589829, -74.32774801519062],
  },
  {
    address: '151 Philadelphia Ave, Egg Harbor City, NJ 08215',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.531103405092786, -74.64642534195727],
  },
  {
    address: '100 Ocean Terrace, Seaside Heights, NJ 08751',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.93836447233783, -74.07164314140117],
  },
  {
    address: '634 Avenue C, Southampton Township, NJ 08088',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.8802033097018, -74.663555407431],
  },
  {
    address: '444 NJ-37, Toms River, NJ 08753',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.95720238635255, -74.16371007783344],
  },
  {
    address: '592 Winks Ln, Bensalem, PA 19020',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.083765801508, -74.9207123592496],
  },
  {
    address: '750 Lido Blvd, Lido Beach, NY 11561',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.59116928236695, -73.61069856816957],
  },
  {
    address: '14 School House Rd, Somerset, NJ 08873',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.5272171935067, -74.5479227062315],
  },
  {
    address: '1 Aviation Rd, Brooklyn, NY 11234',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.58164452043177, -73.88332195775854],
  },
  {
    address: '39 Hillcrest Ave, Morristown, NJ 07960',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.7983305368107, -74.4934106706642],
  },
  {
    address: '962 McAfee Glenwood Rd, Glenwood, NJ 07418',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.250515546512055, -74.47812991719599],
  },
  {
    address: '264 Oxford Rd, Chester, NY 10918',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.372297519499504, -74.2224358020061],
  },
  {
    address: 'Woodbury Center, Woodbury, CT 06798',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.5353177424986, -73.2052125930786],
  },
  {
    address: '68 Mt Rutsen Rd, Rhinebeck, NY 12572',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.9519015781116, -73.9272025837563],
  },
];
export const sampleSoftwareUpdateData: LatLngTuple[] = [
  [39.0837465589866, -74.738984243013],
  [39.2188169059809, -73.7829109504819],
  [39.2720278480556, -74.6873955936171],
  [39.5216046036221, -73.4369817492552],
  [39.531165964203, -73.5939148222096],
  [39.7673744636122, -74.6526707415469],
  [39.8660820226651, -73.6154184192419],
  [39.8802033097018, -74.663555407431],
  [39.8804713748395, -73.3574278722517],
  [40.083765801508, -74.9207123592496],
  [40.4684711184818, -73.2868975945748],
  [40.5272171935067, -74.5479227062315],
  [40.5810334947892, -73.8857360403053],
  [40.7983305368107, -74.4934106706642],
  [41.2440839870833, -74.4803175274283],
  [41.3723781143781, -74.2235516360961],
  [41.5353177424986, -73.2052125930786],
  [41.9519015781116, -73.9272025837563],
];

export const samplePartsReplacementData1: samplePinDataObj[] = [
  {
    address: 'Mulford Creek Meadow, Middle Township, NJ 08247',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.0670674315188, -74.7888174215332],
  },
  {
    address: '1 Commonwealth Ave, Strathmere, NJ 08248',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.199230946702805, -74.65453882262375],
  },
  {
    address: '864 Madison Ave, New York, NY 10021',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.770997404165996, -73.96635313456025],
  },
  {
    address: '724 Sterling Pl, Brooklyn, NY 11216',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.67316962785271, -73.95466008113308],
  },
  {
    address: '225 W 35th St A, New York, NY 10001',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.75246001659261, -73.99111283736333],
  },
  {
    address: '88 Madison Ave, New York, NY 10016',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.74480005183195, -73.98553521714508],
  },
  {
    address: '156 10th Ave, New York, NY 10011',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.74581717356833, -74.00563252311164],
  },
  {
    address: '63 Carmine St, New York, NY 10014',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.73012138152604, -74.0045322756792],
  },
  {
    address: 'Bass River Wetland Mitigation Site, Bass River, NJ',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.6097514634021, -74.4667183374986],
  },
  {
    address: '54 Pearl St, New York, NY 10004',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.70393743146999, -74.01113128223064],
  },
  {
    address: '99 Schermerhorn St, Brooklyn, NY 11201',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.69120895119814, -73.99013925765128],
  },
  {
    address: '208 NJ-70, Medford, NJ 08055',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.90668537387386, -74.82170582270172],
  },
  {
    address: 'Woodland Township School District, Woodland, NJ',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.8454531279858, -74.5252153091133],
  },
  {
    address: '1131 Bayview Ave, Bayville, NJ 08721',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.87976518165457, -74.14632603260728],
  },
  {
    address: '127 Carteret Ave, Seaside Heights, NJ 08751',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.94729572511924, -74.07378026107354],
  },
  {
    address: '1209 SW Central Ave, Seaside Park, NJ 08752',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.914618564730645, -74.08050882122738],
  },
  {
    address: '500 Boardwalk, Seaside Heights, NJ 08751',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [39.94114616991672, -74.07113192038976],
  },
  {
    address: '650 Rancocas Rd, Westampton, NJ 08060',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.0072817355394, -74.8476968277246],
  },
  {
    address: '173 County Rd 526, Allentown, NJ 08501',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.17059735590034, -74.53823573793447],
  },
  {
    address: '663 NY-109, West Babylon, NY 11704',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.71580719918439, -73.38103727396836],
  },
  {
    address: '2 Cornwall Dr, East Brunswick, NJ 08816',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.4112706887536, -74.4211663743481],
  },
  {
    address: 'Hudson Rd, Sandy Hook, NJ 07732',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.46701637373315, -74.00194391064318],
  },
  {
    address: '65 Shady Ln, Bound Brook, NJ 08805',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.5771487061866, -74.5387106719427],
  },
  {
    address: '1293 Roosevelt Ave C#101, Carteret, NJ 07008',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.593413777111905, -74.24239339375629],
  },
  {
    address: '1351 Forest Ave, Staten Island, NY 10302',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.62623705125803, -74.13555445610577],
  },
  {
    address: '50-J International Dr S, Flanders, NJ 07836',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.88605793178388, -74.70805117545083],
  },
  {
    address: '333 Bayville Ave, Bayville, NY 11709',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.90957483288787, -73.54413090097991],
  },
  {
    address: '463 Elm St, Stamford, CT 06902',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.050558008866226, -73.52706476126006],
  },
  {
    address: '5129 Berkshire Valley Rd, Oak Ridge, NJ 07438',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.98923424672743, -74.5374396312437],
  },
  {
    address: '2-12 Richard Ct, Butler, NJ 07405',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [40.995829916792, -74.3366590561345],
  },
  {
    address: '141 Washington St, South Norwalk, CT 06854',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.100742621369065, -73.4161430017659],
  },
  {
    address: '5 River Rd, Wilton, CT 06897',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.1919164853321, -73.43183280054015],
  },
  {
    address: '72 Stable Ridge Rd, Monroe, CT 06468',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.346077030059, -73.1976555585861],
  },
  {
    address: '318 Roosevelt Dr, Seymour, CT 06483',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.363718615864116, -73.13922780203468],
  },
  {
    address: '25 Kinne Ln, Middletown, NY 10940',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.403665186956076, -74.50277069428518],
  },
  {
    address: '1 Depot Square, Cold Spring, NY 10516',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.417756307232224, -73.96013008371851],
  },
  {
    address: '267 Barnes Rd, Glen Spey, NY 12737',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.439977402814826, -74.78498815169203],
  },
  {
    address: '115 Chestnut Dr, New Windsor, NY 12553',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.48524072906, -74.0182353961281],
  },
  {
    address: '135 Henry Sanford Rd, Bridgewater, CT 06752',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.53729876598417, -73.38960315235693],
  },
  {
    address: '998 NY-22, Pawling, NY 12564',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.59606559143534, -73.58660655708647],
  },
  {
    address: '196 E Duncan Hill Rd, Dover Plains, NY 12522',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.697084316038165, -73.57076245553831],
  },
  {
    address: '266 Berkshire Rd, Dover Plains, NY 12522',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.70675605480177, -73.56040114476937],
  },
  {
    address: '348 Co Rd 95, Obernburg, NY 12767',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.84589230644859, -75.01118139021021],
  },
  {
    address: '9 Norton Rd, Red Hook, NY 12571',
    serial: 'NYC-'.concat(
      Math.floor(10000000 + Math.random() * 90000000).toString()
    ),
    locationStatus: 'curr',
    coords: [41.970152838358224, -73.86472742775977],
  },
];

export const samplePartsReplacementData: LatLngTuple[] = [
  [39.0670674315188, -74.7888174215332],
  [39.0810997097287, -74.5784886456095],
  [39.1049485278782, -74.2032840144821],
  [39.1097801076248, -74.180578856729],
  [39.4539288966917, -73.5891108643264],
  [39.4890006012283, -73.2447207984515],
  [39.5546694451477, -73.2112631066702],
  [39.6019319670741, -73.3158456454985],
  [39.6097514634021, -74.4667183374986],
  [39.6213585992809, -73.6895141717978],
  [39.6258927471936, -73.891507579945],
  [39.7078835447319, -73.6821961645037],
  [39.8454531279858, -74.5252153091133],
  [39.880258389283, -74.1528692347929],
  [39.909218525514, -73.8429203149863],
  [39.9234251158778, -74.0220039044507],
  [39.9423687101807, -74.0572858601809],
  [40.0072817355394, -74.8476968277246],
  [40.1646986547858, -74.5325963883661],
  [40.278553362703, -73.251240065787],
  [40.4112706887536, -74.4211663743481],
  [40.4782736690249, -73.997062865179],
  [40.5771487061866, -74.5387106719427],
  [40.6022732569836, -74.2483004056849],
  [40.6270595393144, -74.1344601083547],
  [40.8850684035569, -74.7036094013602],
  [40.9198494523298, -73.5383886564523],
  [40.9587409745436, -73.4463787591085],
  [40.967099038884, -74.5177446352318],
  [40.995829916792, -74.3366590561345],
  [41.0177279426716, -73.3707743119448],
  [41.267907283036, -73.3452797168866],
  [41.346077030059, -73.1976555585861],
  [41.3580898332875, -73.1431868812069],
  [41.4015948898159, -74.4969259947538],
  [41.4044797320385, -73.9543086462654],
  [41.4384411508217, -74.7822952275164],
  [41.48524072906, -74.0182353961281],
  [41.5338686923496, -73.3918828018941],
  [41.5956167040858, -73.5739670982584],
  [41.6982266914565, -73.5502229053527],
  [41.7045596516691, -73.5595323322341],
  [41.8508028122596, -74.9934730054811],
  [41.9710773720872, -73.8614602303132],
];

export const sampleServiceAData1: samplePinDataObj[] = [
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.0692731027957, -73.8168029678054],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.0787846867461, -73.0030504493043],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1127961664461, -74.2049253559671],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1826877056155, -74.9436292159371],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1860884316266, -73.5877576707862],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1928398101591, -74.4072037772276],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.2914194033947, -74.7982504079118],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.3064802598674, -73.43888113508],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.4650352830067, -73.8461925303563],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5139128062874, -74.6135274469852],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.582724831067, -74.116003124509],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5914844772778, -73.3350436943583],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.690313159721, -74.3275170717388],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.7507440231275, -73.5049988226965],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.8117601731792, -74.8038693717681],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0351369972341, -73.5372291030362],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0496612770949, -73.5490555004217],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1218450593296, -74.9273591265082],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2091413277667, -74.6625403026119],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.243048993405, -74.6460455334745],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3033868917264, -74.8051210474223],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3202350703068, -73.2119676386937],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.4065739130601, -73.7221614252776],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.8173264614306, -74.0023058420047],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.8794719332363, -73.6505395788699],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.0004718001001, -74.1326868534088],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.0347703271545, -73.8834566259757],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.0902629909106, -73.8397180489264],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.308401576709, -73.6997285690159],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.4266849113628, -74.9603347950615],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6117308996618, -73.5609712814912],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.645284909755, -74.3849363895133],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6716558516491, -73.8336415453814],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7263063562568, -74.292316426523],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7404579026625, -73.5661107092164],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7635304650757, -73.4528848538175],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.9207085992675, -73.9923426560126],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.9417091845535, -74.9989824364893],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.9769941540435, -73.1812668098137],
  },
];

export const sampleServiceAData: LatLngTuple[] = [
  [39.0692731027957, -73.8168029678054],
  [39.0787846867461, -73.0030504493043],
  [39.1127961664461, -74.2049253559671],
  [39.1826877056155, -74.9436292159371],
  [39.1860884316266, -73.5877576707862],
  [39.1928398101591, -74.4072037772276],
  [39.2914194033947, -74.7982504079118],
  [39.3064802598674, -73.43888113508],
  [39.4650352830067, -73.8461925303563],
  [39.5139128062874, -74.6135274469852],
  [39.582724831067, -74.116003124509],
  [39.5914844772778, -73.3350436943583],
  [39.690313159721, -74.3275170717388],
  [39.7507440231275, -73.5049988226965],
  [39.8117601731792, -74.8038693717681],
  [40.0351369972341, -73.5372291030362],
  [40.0496612770949, -73.5490555004217],
  [40.1218450593296, -74.9273591265082],
  [40.2091413277667, -74.6625403026119],
  [40.243048993405, -74.6460455334745],
  [40.3033868917264, -74.8051210474223],
  [40.3202350703068, -73.2119676386937],
  [40.4065739130601, -73.7221614252776],
  [40.8173264614306, -74.0023058420047],
  [40.8794719332363, -73.6505395788699],
  [41.0004718001001, -74.1326868534088],
  [41.0347703271545, -73.8834566259757],
  [41.0902629909106, -73.8397180489264],
  [41.308401576709, -73.6997285690159],
  [41.4266849113628, -74.9603347950615],
  [41.6117308996618, -73.5609712814912],
  [41.645284909755, -74.3849363895133],
  [41.6716558516491, -73.8336415453814],
  [41.7263063562568, -74.292316426523],
  [41.7404579026625, -73.5661107092164],
  [41.7635304650757, -73.4528848538175],
  [41.9207085992675, -73.9923426560126],
  [41.9417091845535, -74.9989824364893],
  [41.9769941540435, -73.1812668098137],
];

export const sampleServiceBData1: samplePinDataObj[] = [
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.0073985152412, -73.415113822557],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.2130695970263, -74.0580235202797],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.3565854448825, -73.3122998634353],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.7445182101801, -73.7106266580522],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.8295117707457, -73.4755857428536],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.9102771843318, -74.1165935480967],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0962343399879, -74.0613669422455],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1291243357118, -74.9585728729144],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1940332413651, -73.4358002846129],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3813452618197, -73.4207413410768],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3914493680932, -73.436624834314],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.4097084968816, -73.5768266478553],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.4117693617009, -73.114571750164],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.4971623939928, -74.6060488233343],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.5315518088173, -73.4608370624483],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.5477411411703, -74.6635038526729],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.5666828250978, -73.3728572619148],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.598557921825, -74.8873220328242],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.7616147680674, -74.9224837790243],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.8534975622315, -73.9907482462004],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.8747895003762, -73.2951466618106],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.083361554658, -74.2202236317098],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.2194398625288, -74.9848404782824],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.2928429022431, -74.4299742425792],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3038165366743, -73.4981266199611],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3127418344375, -74.4258291083388],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3548801057041, -73.7725276332349],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3886818031315, -74.8899976410903],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.8019679514691, -73.6952347918414],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.98771632649, -74.020863765385],
  },
];

export const sampleServiceBData: LatLngTuple[] = [
  [39.0073985152412, -73.415113822557],
  [39.2130695970263, -74.0580235202797],
  [39.3565854448825, -73.3122998634353],
  [39.7445182101801, -73.7106266580522],
  [39.8295117707457, -73.4755857428536],
  [39.9102771843318, -74.1165935480967],
  [40.0962343399879, -74.0613669422455],
  [40.1291243357118, -74.9585728729144],
  [40.1940332413651, -73.4358002846129],
  [40.3813452618197, -73.4207413410768],
  [40.3914493680932, -73.436624834314],
  [40.4097084968816, -73.5768266478553],
  [40.4117693617009, -73.114571750164],
  [40.4971623939928, -74.6060488233343],
  [40.5315518088173, -73.4608370624483],
  [40.5477411411703, -74.6635038526729],
  [40.5666828250978, -73.3728572619148],
  [40.598557921825, -74.8873220328242],
  [40.7616147680674, -74.9224837790243],
  [40.8534975622315, -73.9907482462004],
  [40.8747895003762, -73.2951466618106],
  [41.083361554658, -74.2202236317098],
  [41.2194398625288, -74.9848404782824],
  [41.2928429022431, -74.4299742425792],
  [41.3038165366743, -73.4981266199611],
  [41.3127418344375, -74.4258291083388],
  [41.3548801057041, -73.7725276332349],
  [41.3886818031315, -74.8899976410903],
  [41.8019679514691, -73.6952347918414],
  [41.98771632649, -74.020863765385],
];

export const sampleServiceCData1: samplePinDataObj[] = [
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.0692756620701, -74.4452894153073],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1127588020172, -73.4874967578799],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1474614946637, -74.5381306773052],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1486004772596, -74.9327052421868],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.233298005769, -73.7731279060245],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.456287965877, -74.6266330750659],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5139892911538, -73.5537383640185],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5314987250604, -74.3889454039745],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.646849275101, -74.4456842127256],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.6920637306757, -73.4860923895612],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.7766897322144, -74.6873564431444],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.8965877629817, -73.7283099354245],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0212760458235, -74.1535780522972],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0689922424499, -73.9280060785823],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.083775975043, -74.4301143474877],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2175000598654, -73.3513233098201],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2177476326469, -74.6100089955144],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2384820093866, -74.0211597760208],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2521926446352, -73.4855868672021],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2525816187263, -73.2476072232239],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3330086716451, -74.4942216812633],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.4893429395743, -74.7402878906578],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.5409242210444, -73.7571443850175],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.6014079379383, -73.304973569233],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.6839142281096, -74.4418473541737],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.6897874744609, -74.9173278147355],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.690401983913, -74.2143361354247],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.7381176692434, -74.3891480015591],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.7623310904019, -74.1290564998053],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.7665605044458, -74.7412984413095],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.9105196369346, -74.7011933280155],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.9557033351157, -73.6884539308958],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.9600473849569, -74.2643228867091],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.971530192066, -74.7823693058454],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.9869811974932, -74.3809734010138],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.0429425535258, -74.5121520883404],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.0949872634374, -73.8782481383532],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1531738534104, -74.8946405714378],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1600074954331, -73.954831362702],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1957507063635, -73.1520248963498],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1981462794356, -73.3528625597246],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.2111076891888, -73.4003784377128],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.2673625934403, -74.4822984738275],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3303701551631, -74.0842513241805],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.4356257247273, -73.4820763021708],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.4489057969768, -73.2056995928288],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.5469211637974, -74.6394628626294],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.649595772149, -74.7840893091634],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6510678271297, -74.6407827581279],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6521139584947, -74.4079291857779],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6656043403782, -73.8755674217828],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7069702569861, -73.5469196462072],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7217147483025, -74.5259839664213],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7285238571931, -74.6132004614919],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7294716038741, -73.2573361746036],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7373533770442, -73.2644562772475],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7412586698774, -74.4092017575167],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.7534710525069, -73.6659352919087],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.8314209058881, -74.177071726881],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.8960410277359, -74.4230998032726],
  },
];

export const sampleServiceCData: LatLngTuple[] = [
  [39.0692756620701, -74.4452894153073],
  [39.1127588020172, -73.4874967578799],
  [39.1474614946637, -74.5381306773052],
  [39.1486004772596, -74.9327052421868],
  [39.233298005769, -73.7731279060245],
  [39.456287965877, -74.6266330750659],
  [39.5139892911538, -73.5537383640185],
  [39.5314987250604, -74.3889454039745],
  [39.646849275101, -74.4456842127256],
  [39.6920637306757, -73.4860923895612],
  [39.7766897322144, -74.6873564431444],
  [39.8965877629817, -73.7283099354245],
  [40.0212760458235, -74.1535780522972],
  [40.0689922424499, -73.9280060785823],
  [40.083775975043, -74.4301143474877],
  [40.2175000598654, -73.3513233098201],
  [40.2177476326469, -74.6100089955144],
  [40.2384820093866, -74.0211597760208],
  [40.2521926446352, -73.4855868672021],
  [40.2525816187263, -73.2476072232239],
  [40.3330086716451, -74.4942216812633],
  [40.4893429395743, -74.7402878906578],
  [40.5409242210444, -73.7571443850175],
  [40.6014079379383, -73.304973569233],
  [40.6839142281096, -74.4418473541737],
  [40.6897874744609, -74.9173278147355],
  [40.690401983913, -74.2143361354247],
  [40.7381176692434, -74.3891480015591],
  [40.7623310904019, -74.1290564998053],
  [40.7665605044458, -74.7412984413095],
  [40.9105196369346, -74.7011933280155],
  [40.9557033351157, -73.6884539308958],
  [40.9600473849569, -74.2643228867091],
  [40.971530192066, -74.7823693058454],
  [40.9869811974932, -74.3809734010138],
  [41.0429425535258, -74.5121520883404],
  [41.0949872634374, -73.8782481383532],
  [41.1531738534104, -74.8946405714378],
  [41.1600074954331, -73.954831362702],
  [41.1957507063635, -73.1520248963498],
  [41.1981462794356, -73.3528625597246],
  [41.2111076891888, -73.4003784377128],
  [41.2673625934403, -74.4822984738275],
  [41.3303701551631, -74.0842513241805],
  [41.4356257247273, -73.4820763021708],
  [41.4489057969768, -73.2056995928288],
  [41.5469211637974, -74.6394628626294],
  [41.649595772149, -74.7840893091634],
  [41.6510678271297, -74.6407827581279],
  [41.6521139584947, -74.4079291857779],
  [41.6656043403782, -73.8755674217828],
  [41.7069702569861, -73.5469196462072],
  [41.7217147483025, -74.5259839664213],
  [41.7285238571931, -74.6132004614919],
  [41.7294716038741, -73.2573361746036],
  [41.7373533770442, -73.2644562772475],
  [41.7412586698774, -74.4092017575167],
  [41.7534710525069, -73.6659352919087],
  [41.8314209058881, -74.177071726881],
  [41.8960410277359, -74.4230998032726],
];

export const sampleServiceDData1: samplePinDataObj[] = [
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1096556377597, -73.19202913763],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1589067899622, -73.2471855897456],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.1780638021883, -74.8472285605967],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.2214837586507, -73.7358417408541],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.237267551478, -73.8296010554768],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.2396288341843, -74.3478712444194],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.4247899388429, -73.6394391306676],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.4602302759886, -74.579705549404],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5280920409132, -74.6059668338858],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5459200304467, -73.6875465619378],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.5704309323337, -74.0915501406416],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.6072355953511, -73.7723647640087],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.6639252968598, -74.514764574822],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.7574741011485, -74.3169574225321],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.7790994294919, -73.6074199257419],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.8728133530822, -74.4100804445334],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.8867792612873, -73.9466389105655],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.9214932108298, -73.5118206199259],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [39.9397054547444, -74.4226475101896],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0464655214455, -74.8892604000866],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.0876274735201, -74.7274225763977],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1123752382118, -73.7358749886043],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1599589714315, -73.4397171405144],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1630038486328, -74.3463445659727],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.1778350367676, -74.8281941870227],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.2725089844316, -74.8055894030258],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3287424428854, -74.5225310968235],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.3719341699034, -74.1971272141673],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.467445145594, -74.7653308948502],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.560995520791, -73.4594483147375],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.737763091689, -73.6071639764123],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.7976277673151, -74.9790351013653],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.8610291150399, -73.3446103814058],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [40.8944002487697, -74.0427698465064],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1079004688654, -73.6101756724529],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1263489169069, -73.5913500427268],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1340856363531, -74.4758357480168],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.1631430746056, -74.3704881384037],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.2180889700539, -74.4480499266647],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3304202810396, -73.511207764037],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.3596629272215, -74.8749511917122],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.374841488665, -74.0167383109219],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.4277957670856, -73.8762391675264],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.5987710370682, -73.0394111904316],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6168874918949, -74.7396346698515],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.6514112448785, -74.4690161691979],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.8184213717468, -74.3111144853756],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.8218759095762, -74.7982288417406],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.9399350380991, -74.5945018325001],
  },
  {
    address: '12345 Broadway, New York, NY, 10001',
    serial: 'S123456',
    locationStatus: 'curr',
    coords: [41.9581215076614, -73.2512661446817],
  },
];

export const sampleServiceDData: LatLngTuple[] = [
  [39.1096556377597, -73.19202913763],
  [39.1589067899622, -73.2471855897456],
  [39.1780638021883, -74.8472285605967],
  [39.2214837586507, -73.7358417408541],
  [39.237267551478, -73.8296010554768],
  [39.2396288341843, -74.3478712444194],
  [39.4247899388429, -73.6394391306676],
  [39.4602302759886, -74.579705549404],
  [39.5280920409132, -74.6059668338858],
  [39.5459200304467, -73.6875465619378],
  [39.5704309323337, -74.0915501406416],
  [39.6072355953511, -73.7723647640087],
  [39.6639252968598, -74.514764574822],
  [39.7574741011485, -74.3169574225321],
  [39.7790994294919, -73.6074199257419],
  [39.8728133530822, -74.4100804445334],
  [39.8867792612873, -73.9466389105655],
  [39.9214932108298, -73.5118206199259],
  [39.9397054547444, -74.4226475101896],
  [40.0464655214455, -74.8892604000866],
  [40.0876274735201, -74.7274225763977],
  [40.1123752382118, -73.7358749886043],
  [40.1599589714315, -73.4397171405144],
  [40.1630038486328, -74.3463445659727],
  [40.1778350367676, -74.8281941870227],
  [40.2725089844316, -74.8055894030258],
  [40.3287424428854, -74.5225310968235],
  [40.3719341699034, -74.1971272141673],
  [40.467445145594, -74.7653308948502],
  [40.560995520791, -73.4594483147375],
  [40.737763091689, -73.6071639764123],
  [40.7976277673151, -74.9790351013653],
  [40.8610291150399, -73.3446103814058],
  [40.8944002487697, -74.0427698465064],
  [41.1079004688654, -73.6101756724529],
  [41.1263489169069, -73.5913500427268],
  [41.1340856363531, -74.4758357480168],
  [41.1631430746056, -74.3704881384037],
  [41.2180889700539, -74.4480499266647],
  [41.3304202810396, -73.511207764037],
  [41.3596629272215, -74.8749511917122],
  [41.374841488665, -74.0167383109219],
  [41.4277957670856, -73.8762391675264],
  [41.5987710370682, -73.0394111904316],
  [41.6168874918949, -74.7396346698515],
  [41.6514112448785, -74.4690161691979],
  [41.8184213717468, -74.3111144853756],
  [41.8218759095762, -74.7982288417406],
  [41.9399350380991, -74.5945018325001],
  [41.9581215076614, -73.2512661446817],
];

export const sampleUSAData: number[][] = [
  [37.0440232441761, -110.957637010608],
  [37.0312973891851, -121.924807086587],
  [41.6018179324456, -124.714303035755],
  [38.0632160333917, -122.785590051208],
  [38.5933753075078, -122.253485338297],
  [44.8390582932625, -122.147289726418],
  [41.9797265378293, -122.052122695837],
  [32.7483992893249, -110.37044780748],
  [35.458217411302, -120.185920059215],
  [42.5329524385743, -119.586941677146],
  [38.482380741043, -119.15386559628],
  [39.0877846463118, -118.972080963198],
  [38.4964939323254, -118.465712041594],
  [40.0029187526088, -118.335378296208],
  [32.8970157376025, -118.303200765047],
  [35.2318182268646, -95.277740180958],
  [46.9832063619979, -117.502583401743],
  [44.6562437980901, -117.340450115502],
  [46.0332906839903, -117.322906306013],
  [33.0306694554165, -117.150947220623],
  [32.1129214689136, -116.24834556086],
  [28.0803156713955, -114.533699811902],
  [46.7149404215161, -114.521532808896],
  [34.9234316928778, -114.479776623193],
  [38.0259255361743, -114.08838973986],
  [36.0526994164102, -113.922598331235],
  [30.7747067988385, -113.528556048404],
  [35.1536769943777, -113.146070884541],
  [25.9304222986102, -113.017856847029],
  [30.988703180803, -111.61817858601],
  [40.5061863558367, -111.41129107913],
  [27.8704368241597, -111.273545057513],
  [46.1698808681685, -110.79867375223],
  [35.3566875502001, -109.841520097572],
  [34.8629649768118, -108.201386856847],
  [41.3785388886463, -108.052461693995],
  [40.4398494060151, -105.677667669952],
  [35.2210665007588, -105.371909634676],
  [30.281503767008, -105.080288894475],
  [43.8586674265098, -103.482840281911],
  [29.8143367888406, -103.362669967115],
  [28.781768200919, -103.331407450605],
  [45.6487701467704, -102.942511450965],
  [30.2934950408526, -102.026543073822],
  [33.6966917279642, -100.800703552552],
  [32.3372378500644, -100.460442498326],
  [31.4441928602755, -99.7024001153186],
  [41.7813154333271, -98.9018973913044],
  [36.5992084788159, -98.18140075868],
  [29.7091844435781, -97.7997975805774],
  [30.0010352777317, -97.7646239381284],
  [26.5027160246391, -97.1443932573311],
  [41.4526666966267, -96.5968970567919],
  [44.8685767988209, -96.0914489836432],
  [47.1778236692771, -95.7896017599851],
  [40.9431087570265, -95.5191963543184],
  [32.0431089275517, -94.6643325793557],
  [27.7868340311106, -94.6392494197935],
  [45.9256997900084, -94.4456661809236],
  [46.681648736354, -94.2468578270636],
  [30.9901635553688, -93.607594082132],
  [28.6192055067513, -93.4263961864635],
  [38.4545930433087, -93.3460669601336],
  [32.746301228879, -93.3439976191148],
  [28.6712653508876, -92.6986575140618],
  [32.0596893923357, -91.9875210197642],
  [35.5558672675397, -89.3874121974222],
  [29.8104146351106, -88.9410998928361],
  [37.4256058102474, -88.5583616374061],
  [27.52328357636, -88.5456831455231],
  [42.0574927164707, -88.0707859150134],
  [45.3027781695127, -85.5369392181747],
  [25.4207294371445, -84.8262282270007],
  [25.4852461225819, -84.8103824821301],
  [44.2344664258417, -83.9019002090208],
  [47.4207974711899, -82.8606514185667],
  [38.6967080738395, -82.8246140084229],
  [43.7634283388034, -82.1746085444465],
  [36.0011986666359, -81.4478153381497],
  [25.1908832141198, -81.1475891326554],
  [41.0734755864833, -81.136077477131],
  [37.1607461662497, -81.128299494274],
  [46.4743341328576, -80.824928981252],
  [33.9360582348891, -80.2820873772725],
  [45.8495150916278, -79.7903420184732],
  [41.987675992772, -79.1794844511896],
  [46.1370406076312, -78.7071858537383],
  [28.7129509754013, -78.0549683468416],
  [44.2066681517754, -77.9252902632579],
  [42.384294466814, -77.6634936798364],
  [37.5840258970857, -77.0540500935167],
  [31.9319962435402, -76.5402254690416],
  [26.3132813503034, -75.5166465309449],
  [37.1599551262334, -73.8285850398242],
  [44.8170134050306, -73.2339300350286],
  [27.6326768379658, -73.0442630266771],
  [38.6453300523572, -73.0337166897953],
  [35.5018731220625, -72.104792048689],
  [26.0949611549731, -71.9246688554995],
  [33.8376719038934, -71.1015804815106],
];
