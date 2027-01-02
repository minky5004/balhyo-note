import { type FormEvent, useRef, useState } from 'react'
import { type NewNotebook, RejectedError } from './api.ts'
import { COLORS } from './covers.ts'
import DueDatePicker from './DueDatePicker.tsx'

const PAST_DUE = '꺼낼 날은 내일부터 고를 수 있습니다.'

type Props = {
  today: string
  draft: NewNotebook
  /** 고치는 중인 노트 · 새 노트면 없음 */
  original?: NewNotebook
  onChange: (draft: NewNotebook) => void
  onSave: (notebook: NewNotebook) => Promise<void>
  onCancel: () => void
}

export default function NotebookForm({ today, draft, original, onChange, onSave, onCancel }: Props) {
  const [problem, setProblem] = useState('')
  const [saving, setSaving] = useState(false)
  const [customColor, setCustomColor] = useState(draft.color.startsWith('#') ? draft.color : '#7b5ea7')
  const titleInput = useRef<HTMLInputElement>(null)

  function change(next: NewNotebook) {
    setProblem('')
    onChange(next)
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const title = draft.title.trim()
    if (!title) {
      setProblem('노트의 주제를 적어 주세요.')
      titleInput.current?.focus()
      return
    }
    if (draft.dueOn <= today && draft.dueOn !== original?.dueOn) {
      setProblem(PAST_DUE)
      return
    }
    setProblem('')
    setSaving(true)
    try {
      await onSave({ ...draft, title })
    } catch (error) {
      // 나머지는 여기서 걸러 보내므로, 거절은 적는 사이 자정이 지난 경우
      setProblem(
        error instanceof RejectedError
          ? PAST_DUE
          : '저장 안 됨 — 쓴 내용은 그대로 있습니다. 다시 눌러 주세요.',
      )
      setSaving(false)
    }
  }

  return (
    <form className="maker" noValidate onSubmit={submit}>
      <label htmlFor="title">주제</label>
      <input
        id="title"
        ref={titleInput}
        value={draft.title}
        maxLength={30}
        autoComplete="off"
        autoFocus
        onChange={(event) => change({ ...draft, title: event.target.value })}
      />
      <fieldset>
        <legend>표지 색</legend>
        <div className="swatches">
          {COLORS.map(([color, name]) => (
            <input
              key={color}
              type="radio"
              name="color"
              aria-label={name}
              title={name}
              data-color={color}
              checked={draft.color === color}
              onChange={() => change({ ...draft, color })}
            />
          ))}
          <input
            type="color"
            aria-label="직접 고르기"
            title="직접 고르기"
            data-picked={draft.color === customColor}
            value={customColor}
            // 색을 바꾸지 않고 닫아도 고른 것으로
            onClick={() => change({ ...draft, color: customColor })}
            onChange={(event) => {
              setCustomColor(event.target.value)
              change({ ...draft, color: event.target.value })
            }}
          />
        </div>
        <span aria-hidden="true">{COLORS.find(([color]) => color === draft.color)?.[1] ?? '직접 고른 색'}</span>
      </fieldset>
      <DueDatePicker
        today={today}
        value={draft.dueOn}
        kept={original?.dueOn}
        onChange={(dueOn) => change({ ...draft, dueOn })}
      />
      {problem && (
        <p className="problem" role="alert">
          {problem}
        </p>
      )}
      <div className="actions">
        <button type="submit" disabled={saving}>
          {original ? '고치기' : '만들기'}
        </button>
        <button type="button" className="quiet" disabled={saving} onClick={onCancel}>
          그만두기
        </button>
      </div>
    </form>
  )
}
