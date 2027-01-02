import { useLayoutEffect, useRef } from 'react'

const MIN = 13
/** 모양을 지킨 제목이 이보다 작아지면 단어 중간에서도 줄을 나눈다 */
const MIN_NEAT = 24

/** vertical — 책등처럼 한 줄로 세워 쓴 제목 */
type Props = { text: string; font: string; max: number; vertical?: boolean }

/** 자리를 채우는 가장 큰 글씨로 쓴 제목 */
export default function FitText({ text, font, max, vertical = false }: Props) {
  const box = useRef<HTMLDivElement>(null)
  const label = useRef<HTMLSpanElement>(null)

  useLayoutEffect(() => {
    let stale = false

    const fits = (size: number) => {
      const area = box.current!
      const span = label.current!
      span.style.fontSize = `${size}px`
      return (
        span.offsetWidth <= area.clientWidth &&
        span.offsetHeight <= area.clientHeight &&
        // 글자가 흐르는 방향만 — 줄 높이보다 큰 글꼴은 반대 방향으로 늘 넘치는 값
        (vertical
          ? span.scrollHeight <= span.clientHeight + 1
          : span.scrollWidth <= span.clientWidth + 1)
      )
    }
    const grow = (min: number, whiteSpace: string, overflowWrap: string) => {
      Object.assign(label.current!.style, { whiteSpace, overflowWrap })
      if (!fits(min)) return false
      let low = min
      let high = max
      while (low < high) {
        const middle = Math.ceil((low + high) / 2)
        if (fits(middle)) low = middle
        else high = middle - 1
      }
      fits(low)
      return true
    }
    const fit = () => {
      if (!stale && !grow(MIN_NEAT, vertical ? 'nowrap' : 'normal', 'normal')) grow(MIN, 'normal', 'anywhere')
    }

    fit()
    // 글꼴 파일을 읽은 뒤 달라지는 글자 폭
    document.fonts?.load(`${MIN}px "${font}"`, text).then(fit, () => {})
    return () => {
      stale = true
    }
  }, [text, font, max, vertical])

  return (
    <div className="fit" ref={box}>
      <span ref={label} style={{ fontFamily: `"${font}", 'Pretendard Variable', sans-serif` }}>
        {text}
      </span>
    </div>
  )
}
