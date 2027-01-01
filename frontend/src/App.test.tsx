import { cleanup, render, screen, within } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import App from './App.tsx'

afterEach(cleanup)

test('노트가 없으면 첫 노트를 만들자는 안내와 새 노트 버튼이 보인다', () => {
  render(<App />)

  expect(screen.getByRole('heading', { level: 1 }).textContent).toBe('첫 노트를 만들어 보세요')
  expect(screen.getByRole('button', { name: '새 노트' })).toBeTruthy()
})

test('빈 책장에는 눌러야 할 것이 없다', () => {
  render(<App />)

  const shelf = screen.getByRole('region', { name: '책장' })
  expect(within(shelf).queryAllByRole('button')).toHaveLength(0)
})
