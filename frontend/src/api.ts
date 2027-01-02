/** color — 준비된 색의 이름 또는 직접 고른 색(`#7b5ea7`) · dueOn — 꺼낼 날 */
export type NewNotebook = { title: string; color: string; font: string; dueOn: string }
/** touchedOn — 마지막으로 손댄 날, `2027-01-02` 모양 */
export type Notebook = NewNotebook & { id: number; touchedOn: string }

/** 서버가 내용을 보고 거절한 요청 — 다시 보내도 같은 결과 */
export class RejectedError extends Error {}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, init)
  if (response.status === 400) throw new RejectedError(path)
  if (!response.ok) throw new Error(`${path} ${response.status}`)
  return response.json()
}

/** shiftedDays — 개발 실행에서 넘긴 날수 · 넘길 수 없는 설치한 프로그램은 null */
export type Today = { today: string; shiftedDays: number | null }

export const fetchToday = () => request<Today>('/api/today')

export const shiftToday = (days: number) => request<Today>(`/api/today/shift?days=${days}`, { method: 'POST' })

export const resetToday = () => request<Today>('/api/today/shift', { method: 'DELETE' })

export const fetchNotebooks = () => request<Notebook[]>('/api/notebooks')

const send = (method: string, path: string, body: unknown) =>
  request<Notebook>(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })

export const createNotebook = (notebook: NewNotebook) => send('POST', '/api/notebooks', notebook)

export const updateNotebook = (id: number, { title, color, dueOn }: NewNotebook) =>
  send('PUT', `/api/notebooks/${id}`, { title, color, dueOn })
