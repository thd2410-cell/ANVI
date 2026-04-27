import type { Config } from 'tailwindcss';

const config: Config = {
  content: ['./src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        app: {
          background: '#E6F1FB',
          primary: '#1F5F97',
          controlFill: '#F2F2F2',
          controlBorder: '#DDDDDD',
          success: '#2FCB4B',
          cardBorder: '#1F5F97',
          successContainer: '#ABF6DA',
          errorContainer: '#FFD7DE',
          successText: '#27B57D',
          errorText: '#E74C3C',
          gray: '#F7F7F8',
          blueDark: '#0A3E78',
          surface: '#FFFFFF',
          textPrimary: '#1B1B1F',
          textSecondary: '#8A8F98',
          textInverse: '#FFFFFF',
          blueTint: '#E7F0FF',
          blueTintSoft: '#E4EEF8'
        }
      },
      borderRadius: {
        appSm: '10px',
        appMd: '16px',
        appLg: '22px',
        appXl: '28px'
      },
      boxShadow: {
        app: '0 18px 55px rgba(31, 95, 151, 0.12)',
        panel: '0 26px 80px rgba(10, 62, 120, 0.14)'
      },
      spacing: {
        7.5: '30px',
        10.5: '42px'
      }
    }
  },
  plugins: []
};

export default config;
