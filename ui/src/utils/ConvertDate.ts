export const convertDate = (d: any) => {

  if (!d) {
    return 'Invalid Date';
  }

  const date = d.split('T');

  const dateUTC = new Date(d);

  const hours = dateUTC.getUTCHours();
  const minutes = dateUTC.getUTCMinutes();
  const seconds = dateUTC.getUTCSeconds();

  // Pad single-digit numbers with a leading zero to ensure "hh:mm:ss" format
  const h = String(hours).padStart(2, '0');
  const m = String(minutes).padStart(2, '0');
  const s = String(seconds).padStart(2, '0');

  // const date = new Date(d);

  // Get the local date and time based on the user's device time zone
  // const localDate = date.toLocaleDateString();
  // const localTime = date.toLocaleTimeString([], { hour12: false });

  // if (localDate === 'Invalid Date' || localTime === 'Invalid Date') {
  // return 'Invalid Date';
  //}

  // Return the formatted date and time
  return `${date[0]} ${h}:${m}:${s}`;
};

export const convertMillisecondsToDHMS = (milliseconds: number): string => {

  let seconds = Math.floor(milliseconds / 1000);

  // 2. Calculate hours (can be > 24)
  const hours = Math.floor(seconds / 3600);
  seconds %= 3600; // Remaining seconds after extracting hours

  // 3. Calculate minutes
  const minutes = Math.floor(seconds / 60);
  seconds %= 60; // Remaining seconds after extracting minutes

  // 4. Pad single digits with a leading zero
  const formattedHours = String(hours).padStart(2, '0');
  const formattedMinutes = String(minutes).padStart(2, '0');
  const formattedSeconds = String(seconds).padStart(2, '0');

  return `${formattedHours}:${formattedMinutes}:${formattedSeconds}`;
};

export const convertDateToNumber = (d: string) => {
  const p = d.split('/');
  return +(p[2] + p[1] + p[0]);
};

export const formatDateToDdMmYyyyHhMmSs = (date: Date): string => {
  const padZero = (num: number): string => num.toString().padStart(2, '0');

  const day = padZero(date.getDate());
  const month = padZero(date.getMonth() + 1);
  const year = date.getFullYear();

  const hours = padZero(date.getHours());
  const minutes = padZero(date.getMinutes());
  const seconds = padZero(date.getSeconds());

  return `${day}-${month}-${year}_${hours}-${minutes}-${seconds}`;
};
