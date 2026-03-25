test('check React.createElement wrapper', () => {
  const React = require('react');
  // eslint-disable-next-line no-console
  console.error('CREATE_ELEMENT_TO_STRING:', React.createElement.toString().slice(0,200));
});
