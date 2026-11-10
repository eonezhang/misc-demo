/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        paper: '#f7f8f4',
        ink: '#263b30',
        forest: {
          DEFAULT: '#395e47',
          deep: '#263b30',
          dark: '#1e3025',
          light: '#eaf1e7',
          soft: '#f3f6f0',
        },
        terracotta: {
          DEFAULT: '#b67d5f',
          hover: '#9e674b',
        },
      },
      fontFamily: {
        sans: ['system-ui', '-apple-system', '"Microsoft YaHei"', 'sans-serif'],
        serif: ['Georgia', '"Songti SC"', 'STSong', 'serif'],
        mono: ['ui-monospace', 'SFMono-Regular', 'Menlo', 'Monaco', 'Consolas', 'monospace'],
      },
    },
  },
  plugins: [],
};
