module.exports = {
  presets: [
    ['@babel/preset-react', { runtime: 'automatic', targets: { esmodules: true } }],
    ['@babel/preset-typescript', { allExtensions: true, isTSX: true }],
  ],
  env: {
    test: {
      presets: [
        ['@babel/preset-react', { runtime: 'automatic' }],
        '@babel/preset-typescript',
      ],
    },
  },
};
