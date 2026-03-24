import { render, screen } from '@testing-library/react';
import React from 'react';

describe('Smoke test', () => {
  it('renders without crashing', () => {
    render(<div>Hello World</div>);
    expect(screen.getByText('Hello World')).toBeInTheDocument();
  });
});
