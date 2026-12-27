import { render, screen } from '@testing-library/react'
import { expect, test } from 'vitest'
import App from './App.tsx'

test('첫 화면에 프로그램 이름이 제목으로 보인다', () => {
  render(<App />)

  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('발효 노트')
})
