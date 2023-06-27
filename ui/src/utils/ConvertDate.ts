export const convertDate = (d: string) => {
  const date = new Date(d);

  // Get the local date and time based on the user's device time zone
  const localDate = date.toLocaleDateString();
  const localTime = date.toLocaleTimeString([], { hour12: false });

  // Return the formatted date and time
  return `${localDate}-${localTime}`;
};
