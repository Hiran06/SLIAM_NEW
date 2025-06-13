import { useEffect } from 'react';

export const ScrollToTop = () => {
  const { pathname } = window.location;

  useEffect(() => {
    const element = document.getElementById('clientNav')!;
    if (element) {
      // 👇 Will scroll smoothly to the top of the next section
      element.scrollIntoView({});
    }
  }, [pathname]);

  return null;
};
