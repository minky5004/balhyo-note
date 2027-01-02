import { useEffect, useState } from 'react'
import {
  createNotebook,
  fetchNotebooks,
  fetchToday,
  type NewNotebook,
  type Notebook,
  RejectedError,
} from './api.ts'
import { coverLook, randomFont } from './covers.ts'
import { addDays, dayDate, longDate, shortDate } from './dates.ts'
import FitText from './FitText.tsx'
import NotebookForm from './NotebookForm.tsx'

const BLANK = { title: '', color: 'WHITE', font: 'Nanum Pen Script' }

/** 꺼낼 날이 가장 가까운 노트 · 같은 날이면 먼저 만든 것 */
const nextNotebook = (notebooks: Notebook[], today: string) =>
  notebooks
    .filter((notebook) => notebook.dueOn > today)
    .sort((a, b) => a.dueOn.localeCompare(b.dueOn) || a.id - b.id)
    .at(0)

export default function App() {
  const [shelf, setShelf] = useState<{ today: string; notebooks: Notebook[] } | null>(null)
  const [failed, setFailed] = useState(false)
  const [draft, setDraft] = useState<NewNotebook | null>(null)
  // 입력 칸이 닫힌 뒤 키보드 위치를 되돌릴 자리
  const [returning, setReturning] = useState(false)

  function load() {
    setFailed(false)
    Promise.all([fetchToday(), fetchNotebooks()]).then(
      ([today, notebooks]) => setShelf({ today, notebooks }),
      () => setFailed(true),
    )
  }
  useEffect(load, [])

  // 작업 표시줄에 남아 며칠씩 켜져 있는 창의 날짜
  async function refreshToday() {
    const today = await fetchToday()
    setShelf((now) => now && { ...now, today })
    return today
  }

  async function openForm(shownToday: string) {
    const today = await refreshToday().catch(() => shownToday)
    setDraft({ ...BLANK, font: randomFont(), dueOn: addDays(today, 3) })
  }

  function closeForm() {
    setDraft(null)
    setReturning(true)
  }

  async function save(notebook: NewNotebook) {
    const made = await createNotebook(notebook).catch(async (error) => {
      if (error instanceof RejectedError) await refreshToday().catch(() => {})
      throw error
    })
    setShelf((now) => now && { ...now, notebooks: [made, ...now.notebooks] })
    closeForm()
  }

  const empty = shelf?.notebooks.length === 0
  const next = shelf && nextNotebook(shelf.notebooks, shelf.today)
  const cover = draft ?? (empty ? BLANK : null)

  return (
    <main>
      <div className="guide">
        {failed && (
          <>
            <h1>책장을 불러오지 못했습니다</h1>
            <p>노트는 컴퓨터에 그대로 있습니다.</p>
            <button type="button" onClick={load}>
              다시 시도
            </button>
          </>
        )}
        {shelf && (
          <>
            <p className="today">{longDate(shelf.today)}</p>
            {draft ? (
              <>
                <h1>새 노트</h1>
                <NotebookForm
                  today={shelf.today}
                  draft={draft}
                  onChange={setDraft}
                  onSave={save}
                  onCancel={closeForm}
                />
              </>
            ) : (
              <>
                <h1>{empty ? '첫 노트를 만들어 보세요' : '오늘은 꺼낼 노트가 없습니다'}</h1>
                {empty && <p>주제를 적고 다시 볼 날을 정하면, 그날 책장에서 꺼내 드립니다.</p>}
                {next && (
                  <p>
                    다음은 {dayDate(next.dueOn)}, {next.title}입니다.
                  </p>
                )}
                <button
                  type="button"
                  className={empty ? undefined : 'quiet'}
                  autoFocus={returning}
                  onClick={() => openForm(shelf.today)}
                >
                  새 노트
                </button>
              </>
            )}
          </>
        )}
      </div>
      <section className="shelf" aria-label="책장">
        {cover && (
          <div className="book cover" {...coverLook(cover.color)} aria-hidden={!draft}>
            <FitText text={cover.title.trim() || '무엇을 적어 둘까요?'} font={cover.font} max={60} />
            <small>메모 0장</small>
          </div>
        )}
        <ul>
          {shelf?.notebooks.map((notebook) => (
            <li
              key={notebook.id}
              className="book spine"
              {...coverLook(notebook.color)}
              // 만든 순서로 정해져 새 노트가 꽂혀도 그대로인 높이
              data-height={notebook.id % 7}
              title={notebook.title}
            >
              <small>{shortDate(notebook.touchedOn)}</small>
              <FitText text={notebook.title} font={notebook.font} max={76} vertical />
              <small>0장</small>
            </li>
          ))}
        </ul>
      </section>
    </main>
  )
}
