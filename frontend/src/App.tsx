import { useEffect, useState } from 'react'
import {
  createNotebook,
  fetchNotebooks,
  fetchToday,
  type NewNotebook,
  type Notebook,
  RejectedError,
  resetToday,
  shiftToday,
  type Today,
  updateNotebook,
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
  const [shelf, setShelf] = useState<(Today & { notebooks: Notebook[] }) | null>(null)
  const [failed, setFailed] = useState(false)
  const [draft, setDraft] = useState<NewNotebook | null>(null)
  const [original, setOriginal] = useState<Notebook>()
  // 입력 칸이 닫힌 뒤 키보드 위치를 되돌릴 책등 또는 새 노트 버튼
  const [returnTo, setReturnTo] = useState<number | 'new'>()

  function load() {
    setFailed(false)
    Promise.all([fetchToday(), fetchNotebooks()]).then(
      ([today, notebooks]) => setShelf({ ...today, notebooks }),
      () => setFailed(true),
    )
  }
  useEffect(load, [])

  // 작업 표시줄에 남아 며칠씩 켜져 있는 창의 날짜
  async function refreshToday(request = fetchToday) {
    const today = await request()
    setShelf((now) => now && { ...now, ...today })
    return today.today
  }

  async function openForm(shownToday: string, notebook?: Notebook) {
    const today = await refreshToday().catch(() => shownToday)
    setOriginal(notebook)
    setDraft(notebook ?? { ...BLANK, font: randomFont(), dueOn: addDays(today, 3) })
  }

  function closeForm() {
    setDraft(null)
    setReturnTo(original?.id ?? 'new')
  }

  async function save(notebook: NewNotebook) {
    const saving = original ? updateNotebook(original.id, notebook) : createNotebook(notebook)
    const saved = await saving.catch(async (error) => {
      if (error instanceof RejectedError) await refreshToday().catch(() => {})
      throw error
    })
    setShelf(
      (now) =>
        now && {
          ...now,
          notebooks: original
            ? now.notebooks.map((notebook) => (notebook.id === saved.id ? saved : notebook))
            : [saved, ...now.notebooks],
        },
    )
    closeForm()
  }

  const empty = shelf?.notebooks.length === 0
  const next = shelf && nextNotebook(shelf.notebooks, shelf.today)
  const editing = draft && original
  const cover = draft ?? (empty ? BLANK : null)
  const coverFace = cover && (
    <div className="book cover" {...coverLook(cover.color)} aria-hidden={!draft}>
      <FitText text={cover.title.trim() || '무엇을 적어 둘까요?'} font={cover.font} max={60} />
      <small>메모 0장</small>
    </div>
  )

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
            <p className={shelf.shiftedDays ? 'today shifted' : 'today'}>{longDate(shelf.today)}</p>
            {draft ? (
              <>
                <h1>{original ? '노트 고치기' : '새 노트'}</h1>
                <NotebookForm
                  today={shelf.today}
                  draft={draft}
                  original={original}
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
                  autoFocus={returnTo === 'new'}
                  onClick={() => openForm(shelf.today)}
                >
                  새 노트
                </button>
              </>
            )}
            {/* 꺼낼 날의 7일 뒤와 헷갈리지 않게, 입력 칸이 열리면 숨김 */}
            {shelf.shiftedDays !== null && !draft && (
              <div className="shifter">
                <small>개발용 · 날짜 넘겨 보기</small>
                <button type="button" className="quiet" onClick={() => refreshToday(() => shiftToday(1))}>
                  하루 뒤
                </button>
                <button type="button" className="quiet" onClick={() => refreshToday(() => shiftToday(7))}>
                  7일 뒤
                </button>
                {shelf.shiftedDays > 0 && (
                  <button type="button" className="quiet" onClick={() => refreshToday(resetToday)}>
                    진짜 오늘로
                  </button>
                )}
              </div>
            )}
          </>
        )}
      </div>
      <section className="shelf" aria-label="책장">
        {!editing && coverFace}
        <ul>
          {shelf?.notebooks.map((notebook) => (
            <li key={notebook.id}>
              {editing && original.id === notebook.id ? (
                coverFace
              ) : (
                <button
                  type="button"
                  className="book spine"
                  {...coverLook(notebook.color)}
                  // 만든 순서로 정해져 새 노트가 꽂혀도 그대로인 높이
                  data-height={notebook.id % 7}
                  title={notebook.title}
                  aria-label={`${notebook.title} 고치기`}
                  // 다른 책을 눌러 쓰던 내용을 잃지 않게
                  disabled={!!draft}
                  autoFocus={returnTo === notebook.id}
                  onClick={() => openForm(shelf.today, notebook)}
                >
                  <small>{shortDate(notebook.touchedOn)}</small>
                  <FitText text={notebook.title} font={notebook.font} max={76} vertical />
                  <small>0장</small>
                </button>
              )}
            </li>
          ))}
        </ul>
      </section>
    </main>
  )
}
