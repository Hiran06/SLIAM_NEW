export const convertDate = (d: string) => {
  const datetime = new Date(d);
  return datetime.toLocaleDateString();
};
