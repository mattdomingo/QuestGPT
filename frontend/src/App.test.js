import { render, screen } from '@testing-library/react';
import App from './App';

test('renders start screen with play button', () => {
  render(<App />);
  const playButton = screen.getByText(/play/i);
  expect(playButton).toBeInTheDocument();
});
