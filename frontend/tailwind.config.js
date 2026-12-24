/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#040812',
          900: '#070F22',
          800: '#0C1833',
          700: '#13244A',
          600: '#1C356A',
        },
        broadcast: {
          orange: '#F97316',
          amber: '#F59E0B',
          blue: '#2563EB',
          sky: '#38BDF8',
          emerald: '#10B981',
          red: '#EF4444',
        },
      },
      fontFamily: {
        display: ['"Barlow Condensed"', 'system-ui', 'sans-serif'],
        sans: ['Inter', 'system-ui', '-apple-system', 'sans-serif'],
      },
      boxShadow: {
        glowBlue: '0 0 28px rgba(56, 189, 248, 0.22)',
        glowOrange: '0 0 28px rgba(249, 115, 22, 0.28)',
      },
    },
  },
  plugins: [],
};

