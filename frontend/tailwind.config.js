/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          50: '#f0f4f9',
          100: '#dce5f0',
          200: '#bacce2',
          300: '#8eaad0',
          400: '#5d83b8',
          500: '#3b6ea5',
          600: '#2b5284',
          700: '#243b6b',
          800: '#1e3a5f',
          900: '#162945',
          950: '#0d1a2e',
        },
        tealaccent: {
          50: '#f0fdfa',
          100: '#ccfbf1',
          500: '#14b8a6',
          600: '#0d9488',
          700: '#0f766e',
          800: '#115e59',
        },
      },
      fontFamily: {
        sans: ['Inter', 'ui-sans-serif', 'system-ui', '-apple-system', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 2px 0 rgba(15, 23, 42, 0.04), 0 1px 3px 0 rgba(15, 23, 42, 0.03)',
        elevated: '0 10px 30px -10px rgba(15, 23, 42, 0.14)',
      },
    },
  },
  plugins: [],
};
