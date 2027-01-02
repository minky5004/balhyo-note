/** color — 준비된 색의 이름 또는 직접 고른 색(`#7b5ea7`) */
export type NewNotebook = { title: string; color: string; font: string }
/** touchedOn — 마지막으로 손댄 날, `2027-01-02` 모양 */
export type Notebook = NewNotebook & { id: number; touchedOn: string }

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, init)
  if (!response.ok) throw new Error(`${path} ${response.status}`)
  return response.json()
}

export const fetchToday = () => request<{ today: string }>('/api/today').then((body) => body.today)

export const fetchNotebooks = () => request<Notebook[]>('/api/notebooks')

export const createNotebook = (notebook: NewNotebook) =>
  request<Notebook>('/api/notebooks', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(notebook),
  })
