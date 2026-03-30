test('check React.createElement wrapper', () => {
  const React = require('react');
  expect(typeof React.createElement).toBe('function');
});
