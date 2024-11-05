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
        'ncr-brand': {
          'dark-teal': '#004E42',
          'light-teal': '#D1E0D7',
          gray: {
            900: '#212121',
            700: '#616161',
            500: '#9E9E9E',
            400: '#BDBDBD',
            300: '#E0E0E0',
            100: '#F5F5F5',
          },
          teal: {
            'tint-1': '#13322B',
            'tint-2': '#285C4D',
            'tint-3': '#507F70',
            'tint-4': '#789F90',
            'tint-5': '#9AB9AD',
          },
          'light-orange': '#FBAB69',
          'bright-orange': '#d33910',
          'light-blue': '#91CFEB',
          'bright-blue': '#2189E8',
          'light-gold': '#FDDC94',
          'bright-gold': '#FBAB00',
        },
      },
      backgroundImage: {
        darkgreen: "url('/src/assets/images/login-bg.jpg')",
        lightgreen: "url('/src/assets/images/lightgreen-linear-pattern.png')",
        wc: "url('/src/assets/images/white-linear-pattern.png')",
      },
      screens: {
        lg: '992px',
        '2xl': '1600px',
      },
    },
  },
  plugins: [],
};
