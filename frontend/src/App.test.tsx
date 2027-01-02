import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from './App.tsx'
import type { Notebook } from './api.ts'

let saved: Notebook[]
let broken: boolean

beforeEach(() => {
  saved = []
  broken = false
  vi.stubGlobal('fetch', async (url: string, init?: RequestInit) => {
    if (broken) throw new TypeError('Failed to fetch')
    if (url === '/api/today') return Response.json({ today: '2027-01-02' })
    if (init?.method !== 'POST') return Response.json(saved)
    const made = { id: saved.length + 1, touchedOn: '2027-01-02', ...JSON.parse(String(init.body)) }
    saved = [made, ...saved]
    return Response.json(made, { status: 201 })
  })
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

const shelf = () => screen.getByRole('region', { name: '책장' })
const openForm = async () => fireEvent.click(await screen.findByRole('button', { name: '새 노트' }))
const write = (title: string) => fireEvent.change(screen.getByLabelText('주제'), { target: { value: title } })
const submit = () => fireEvent.click(screen.getByRole('button', { name: '만들기' }))

test('노트가 없으면 오늘 날짜와 첫 노트를 만들자는 안내가 보인다', async () => {
  render(<App />)

  expect((await screen.findByRole('heading', { level: 1 })).textContent).toBe('첫 노트를 만들어 보세요')
  expect(screen.getByText('1월 2일 토요일')).toBeTruthy()
  expect(within(shelf()).queryAllByRole('listitem')).toHaveLength(0)
})

test('제목과 색을 고르면 표지에 미리 보이고, 만들면 책장에 꽂힌다', async () => {
  render(<App />)
  await openForm()
  write(' 레이싱 게임 ')
  fireEvent.click(screen.getByRole('radio', { name: '주황' }))

  const title = within(shelf()).getByText('레이싱 게임')
  expect(title.closest('[data-color]')?.getAttribute('data-color')).toBe('ORANGE')

  submit()

  const spine = await within(shelf()).findByRole('listitem')
  expect(spine.textContent).toBe('1.2레이싱 게임0장')
  expect(saved[0]).toMatchObject({ title: '레이싱 게임', color: 'ORANGE' })
  expect(screen.queryByLabelText('주제')).toBeNull()
})

test('직접 고른 색이 표지와 책등에 칠해진다', async () => {
  render(<App />)
  await openForm()
  write('레이싱 게임')
  fireEvent.input(screen.getByLabelText('직접 고르기'), { target: { value: '#f0e68c' } })

  const colorOf = (element: HTMLElement) =>
    element.closest<HTMLElement>('[data-color]')!.style.getPropertyValue('--c')
  expect(colorOf(within(shelf()).getByText('레이싱 게임'))).toBe('#f0e68c')

  submit()

  expect(colorOf(await within(shelf()).findByRole('listitem'))).toBe('#f0e68c')
  expect(saved[0].color).toBe('#f0e68c')
})

test('준비된 색을 골랐다가도 전에 직접 고른 색으로 돌아온다', async () => {
  render(<App />)
  await openForm()
  const picker = screen.getByLabelText('직접 고르기')
  fireEvent.input(picker, { target: { value: '#f0e68c' } })
  fireEvent.click(screen.getByRole('radio', { name: '주황' }))
  fireEvent.click(picker)
  write('레이싱 게임')
  submit()

  await within(shelf()).findByRole('listitem')
  expect(saved[0].color).toBe('#f0e68c')
})

test('미리 본 글씨체 그대로 저장한다', async () => {
  render(<App />)
  await openForm()
  write('혼밥 지도')
  const preview = within(shelf()).getByText('혼밥 지도').style.fontFamily

  submit()
  await within(shelf()).findByRole('listitem')

  expect(preview).toContain(saved[0].font)
})

test('제목이 비어 있으면 저장하지 않고 알려 준다', async () => {
  render(<App />)
  await openForm()
  write('   ')
  submit()

  expect(screen.getByRole('alert').textContent).toBe('노트의 주제를 적어 주세요.')
  expect(saved).toHaveLength(0)
})

test('저장에 실패하면 쓴 제목을 남기고, 다시 누르면 저장한다', async () => {
  render(<App />)
  await openForm()
  write('레이싱 게임')
  broken = true
  submit()

  expect((await screen.findByRole('alert')).textContent).toContain('저장 안 됨')
  expect((screen.getByLabelText('주제') as HTMLInputElement).value).toBe('레이싱 게임')

  broken = false
  submit()
  expect(await within(shelf()).findByRole('listitem')).toBeTruthy()
})

test('그만두면 저장하지 않고 안내로 돌아간다', async () => {
  render(<App />)
  await openForm()
  write('레이싱 게임')
  fireEvent.click(screen.getByRole('button', { name: '그만두기' }))

  expect(screen.getByRole('button', { name: '새 노트' })).toBeTruthy()
  expect(saved).toHaveLength(0)
})

test('책장을 불러오지 못하면 알리고, 다시 시도할 수 있다', async () => {
  broken = true
  render(<App />)
  const retry = await screen.findByRole('button', { name: '다시 시도' })

  broken = false
  fireEvent.click(retry)
  await waitFor(() => expect(screen.getByRole('button', { name: '새 노트' })).toBeTruthy())
})
