import { useRef, useState } from 'react'
import { addDays, longDate } from './dates.ts'

type Props = {
  today: string
  /** 직접 적는 중이라 아직 날짜가 아니면 빈 글자 */
  value: string
  onChange: (date: string) => void
}

export default function DueDatePicker({ today, value, onChange }: Props) {
  const [typing, setTyping] = useState(false)
  const dateInput = useRef<HTMLInputElement>(null)

  function pick(date: string) {
    setTyping(false)
    // 연도만 적다 만 칸은 값이 비어 있어 React 가 지우지 못하는 글자
    dateInput.current!.value = ''
    onChange(date)
  }

  return (
    <fieldset>
      <legend>꺼낼 날</legend>
      <div className="due">
        {[3, 7].map((days) => {
          const date = addDays(today, days)
          return (
            <button
              key={days}
              type="button"
              className="quiet"
              aria-pressed={!typing && value === date}
              onClick={() => pick(date)}
            >
              {days}일 뒤
            </button>
          )
        })}
        <input
          ref={dateInput}
          type="date"
          aria-label="직접 적기"
          title="직접 적기"
          min={addDays(today, 1)}
          max="9999-12-31"
          value={typing ? value : ''}
          onChange={(event) => {
            setTyping(true)
            onChange(event.target.value)
          }}
        />
      </div>
      <span>{value > today ? `${longDate(value)}에 꺼냅니다` : '내일부터 고를 수 있습니다'}</span>
    </fieldset>
  )
}
