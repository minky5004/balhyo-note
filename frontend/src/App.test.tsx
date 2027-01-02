import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import App from './App.tsx'
import type { Notebook } from './api.ts'
import { addDays } from './dates.ts'

let saved: Notebook[]
let broken: boolean
let today: string
let shiftedDays: number | null

beforeEach(() => {
  saved = []
  broken = false
  today = '2027-01-02'
  shiftedDays = null
  vi.stubGlobal('fetch', async (url: string, init?: RequestInit) => {
    if (broken) throw new TypeError('Failed to fetch')
    if (url.startsWith('/api/today/shift')) {
      const days = Number(new URLSearchParams(url.split('?')[1]).get('days'))
      shiftedDays = init?.method === 'DELETE' ? 0 : shiftedDays! + days
      today = addDays('2027-01-02', shiftedDays)
    }
    if (url.startsWith('/api/today')) return Response.json({ today, shiftedDays })
    if (!init?.method) return Response.json(saved)
    const body = JSON.parse(String(init.body))
    if (init.method === 'PUT') {
      const id = Number(url.split('/').at(-1))
      const before = saved.find((notebook) => notebook.id === id)!
      if (body.dueOn <= today && body.dueOn !== before.dueOn) return Response.json({}, { status: 400 })
      const after = { ...before, ...body }
      saved = saved.map((notebook) => (notebook.id === id ? after : notebook))
      return Response.json(after)
    }
    if (body.dueOn <= today) return Response.json({}, { status: 400 })
    const made = { id: saved.length + 1, touchedOn: today, ...body }
    saved = [made, ...saved]
    return Response.json(made, { status: 201 })
  })
})

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

const shelf = () => screen.getByRole('region', { name: '책장' })
const openForm = async () => {
  fireEvent.click(await screen.findByRole('button', { name: '새 노트' }))
  await screen.findByLabelText('주제')
}
const choose = (name: string) => fireEvent.click(screen.getByRole('button', { name }))
const pickDate = (date: string) => fireEvent.change(screen.getByLabelText('직접 적기'), { target: { value: date } })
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

  await within(shelf()).findByRole('listitem')
  expect(colorOf(within(shelf()).getByText('레이싱 게임'))).toBe('#f0e68c')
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

test('꺼낼 날은 처음에 3일 뒤이고, 7일 뒤로 바꿀 수 있다', async () => {
  render(<App />)
  await openForm()
  expect(screen.getByRole('button', { name: '3일 뒤' }).getAttribute('aria-pressed')).toBe('true')
  expect(screen.getByText('1월 5일 화요일에 꺼냅니다')).toBeTruthy()

  choose('7일 뒤')
  expect(screen.getByText('1월 9일 토요일에 꺼냅니다')).toBeTruthy()
  write('레이싱 게임')
  submit()

  expect(await screen.findByText('다음은 1월 9일, 레이싱 게임입니다.')).toBeTruthy()
  expect(saved[0].dueOn).toBe('2027-01-09')
})

test('꺼낼 날을 직접 적는다', async () => {
  render(<App />)
  await openForm()
  write('레이싱 게임')
  pickDate('2027-02-10')
  expect(screen.getByRole('button', { name: '3일 뒤' }).getAttribute('aria-pressed')).toBe('false')
  submit()

  await within(shelf()).findByRole('listitem')
  expect(saved[0].dueOn).toBe('2027-02-10')
})

test.each(['2027-01-02', '2026-12-31', ''])('오늘이나 지난 날짜(%s)로는 만들지 않는다', async (date) => {
  render(<App />)
  await openForm()
  write('레이싱 게임')
  pickDate('2027-02-10')
  pickDate(date)
  submit()

  expect(screen.getByRole('alert').textContent).toBe('꺼낼 날은 내일부터 고를 수 있습니다.')
  expect(saved).toHaveLength(0)

  choose('7일 뒤')
  expect(screen.queryByRole('alert')).toBeNull()
})

test('켜 둔 채 날짜가 바뀌어도 새 날짜에서 3일 뒤를 센다', async () => {
  render(<App />)
  await screen.findByText('1월 2일 토요일')
  today = '2027-01-03'
  await openForm()

  expect(screen.getByText('1월 3일 일요일')).toBeTruthy()
  expect(screen.getByText('1월 6일 수요일에 꺼냅니다')).toBeTruthy()
})

test('적는 사이 자정이 지나 지난 날짜가 되면 다시 고르게 한다', async () => {
  render(<App />)
  await openForm()
  write('레이싱 게임')
  pickDate('2027-01-03')
  today = '2027-01-03'
  submit()

  expect((await screen.findByRole('alert')).textContent).toBe('꺼낼 날은 내일부터 고를 수 있습니다.')
  expect(await screen.findByText('1월 3일 일요일')).toBeTruthy()
  expect((screen.getByLabelText('주제') as HTMLInputElement).value).toBe('레이싱 게임')
})

test('다음 노트는 꺼낼 날이 가장 가까운 것이다', async () => {
  saved = [
    { ...note, id: 3, title: '늦은 노트', dueOn: '2027-02-01' },
    { ...note, id: 2, title: '가까운 노트', dueOn: '2027-01-04' },
    { ...note, id: 1, title: '이미 지난 노트', dueOn: '2027-01-01' },
  ]
  render(<App />)

  expect(await screen.findByText('다음은 1월 4일, 가까운 노트입니다.')).toBeTruthy()
})

const note = { color: 'WHITE', font: 'Jua', touchedOn: '2026-12-20', dueOn: '2027-01-05' }
const openSpine = async (title: string) => {
  fireEvent.click(await within(shelf()).findByRole('button', { name: `${title} 고치기` }))
  await screen.findByLabelText('주제')
}
const fix = () => fireEvent.click(screen.getByRole('button', { name: '고치기' }))

test('책등을 누르면 지금 값이 채워진 칸이 열리고, 고치면 그 자리에서 바뀐다', async () => {
  saved = [
    { ...note, id: 3, title: '혼밥 지도' },
    { ...note, id: 2, title: '레이싱 게임', color: '#f0e68c', dueOn: '2027-03-01' },
    { ...note, id: 1, title: '새벽 산책' },
  ]
  render(<App />)
  await openSpine('레이싱 게임')

  expect((screen.getByLabelText('주제') as HTMLInputElement).value).toBe('레이싱 게임')
  expect((screen.getByLabelText('직접 고르기') as HTMLInputElement).value).toBe('#f0e68c')
  expect((screen.getByLabelText('직접 적기') as HTMLInputElement).value).toBe('2027-03-01')

  write('자동차 게임')
  fireEvent.click(screen.getByRole('radio', { name: '주황' }))
  choose('7일 뒤')
  expect(within(shelf()).getByText('자동차 게임')).toBeTruthy()
  fix()

  await within(shelf()).findByRole('button', { name: '자동차 게임 고치기' })
  expect(within(shelf()).getAllByRole('listitem').map((book) => book.textContent)).toEqual([
    '12.20혼밥 지도0장',
    '12.20자동차 게임0장',
    '12.20새벽 산책0장',
  ])
  expect(saved[1]).toEqual({ ...note, id: 2, title: '자동차 게임', color: 'ORANGE', dueOn: '2027-01-09' })
})

test('꺼낼 날이 지난 노트도 날짜를 그대로 두면 고친다', async () => {
  saved = [{ ...note, id: 1, title: '레이싱 게임', dueOn: '2027-01-01' }]
  render(<App />)
  await openSpine('레이싱 게임')
  expect(screen.getByText('1월 1일 금요일이 꺼낼 날입니다')).toBeTruthy()

  write('자동차 게임')
  fix()

  expect(await within(shelf()).findByRole('button', { name: '자동차 게임 고치기' })).toBeTruthy()
})

test('고치다 그만두면 그대로이고, 누르던 책등으로 돌아간다', async () => {
  saved = [{ ...note, id: 1, title: '레이싱 게임' }]
  render(<App />)
  await openSpine('레이싱 게임')
  write('자동차 게임')
  choose('그만두기')

  const spine = within(shelf()).getByRole('button', { name: '레이싱 게임 고치기' })
  expect(document.activeElement).toBe(spine)
  expect(saved[0].title).toBe('레이싱 게임')
})

test('쓰던 내용이 사라지지 않게, 고치는 동안 다른 책등은 눌리지 않는다', async () => {
  saved = [
    { ...note, id: 2, title: '혼밥 지도' },
    { ...note, id: 1, title: '레이싱 게임' },
  ]
  render(<App />)
  await openSpine('레이싱 게임')

  const other = within(shelf()).getByRole('button', { name: '혼밥 지도 고치기' }) as HTMLButtonElement
  expect(other.disabled).toBe(true)
})

test('개발 실행에서는 날짜를 넘겨 보고 진짜 오늘로 돌아온다', async () => {
  shiftedDays = 0
  saved = [
    { ...note, id: 2, title: '가까운 노트', dueOn: '2027-01-04' },
    { ...note, id: 1, title: '늦은 노트', dueOn: '2027-02-01' },
  ]
  render(<App />)
  await screen.findByText('다음은 1월 4일, 가까운 노트입니다.')
  expect(screen.queryByRole('button', { name: '진짜 오늘로' })).toBeNull()

  choose('하루 뒤')
  await screen.findByText('1월 3일 일요일')
  choose('7일 뒤')
  expect(await screen.findByText('1월 10일 일요일')).toBeTruthy()
  expect(screen.getByText('다음은 2월 1일, 늦은 노트입니다.')).toBeTruthy()

  await openForm()
  expect(screen.queryByRole('button', { name: '진짜 오늘로' })).toBeNull()
  choose('그만두기')

  choose('진짜 오늘로')
  expect(await screen.findByText('1월 2일 토요일')).toBeTruthy()
})

test('설치한 프로그램에는 날짜를 넘기는 버튼이 없다', async () => {
  render(<App />)
  await screen.findByText('1월 2일 토요일')

  expect(screen.queryByRole('button', { name: '하루 뒤' })).toBeNull()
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
