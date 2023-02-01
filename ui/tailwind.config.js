module.exports = {
  content: ['./src/**/*.{js,jsx,ts,tsx}', './public/indexedDB.html'],
  theme: {
    extend: {
      colors: {
        ncr: {
          accent: '#6cb42d',
          primary: '#54b948',
          green: '#54b948',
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
