/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        paper: '#faf9f4',
        ink: '#263c2d',
        forest: {
          DEFAULT: '#395e47',
          deep: '#263c2d',
          dark: '#1e3024',
          light: '#eaf1e7',
          soft: '#eff5ed',
        },
        terracotta: {
          DEFAULT: '#bd826d',
          hover: '#a8715d',
          soft: '#f9eee9',
        },
      },
      fontFamily: {
        serif: ['"Noto Serif SC"', '"Songti SC"', 'STSong', 'serif'],
        sans: ['"Noto Sans SC"', '"Microsoft YaHei"', 'system-ui', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
