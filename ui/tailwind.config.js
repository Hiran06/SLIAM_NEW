module.exports = {
  content: ['./src/**/*.{js,jsx,ts,tsx}', './public/indexedDB.html'],
  theme: {
    extend: {
      colors: {
        manawan: {
          accent: '#6cb42d',
          dark: '#3b3b3b',
          darker: '#0a0a0a',
        },
      },
      screens: {
        lg: '992px',
        '2xl': '1600px',
      },
    },
  },
  plugins: [],
};
