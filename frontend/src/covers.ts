import type { CSSProperties } from 'react'

export const COLORS = [
  ['WHITE', '흰색'],
  ['YELLOW', '노랑'],
  ['BLACK', '검정'],
  ['ORANGE', '주황'],
  ['GREEN', '초록'],
  ['PINK', '분홍'],
  ['BLUE', '파랑'],
] as const

/** 0(검정)부터 1(흰색)까지, 눈에 보이는 밝기 — WCAG 상대 휘도 */
function luminance(hex: string) {
  const [r, g, b] = [1, 3, 5].map((start) => {
    const value = parseInt(hex.slice(start, start + 2), 16) / 255
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4
  })
  return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

/** color — 준비된 색의 이름 또는 직접 고른 색(`#7b5ea7`). 직접 고른 색에는 더 잘 읽히는 글씨 색 */
export function coverLook(color: string) {
  const style = color.startsWith('#')
    ? ({ '--c': color, '--t': luminance(color) > 0.179 ? '#000' : '#fff' } as CSSProperties)
    : undefined
  return { 'data-color': color, style }
}

/** 노트에 이름 그대로 저장되는 글씨체 — 지우거나 이름을 바꾸면 이미 만든 노트의 글씨체가 사라진다 */
const FONTS = [
  'Black Han Sans',
  'Do Hyeon',
  'Song Myung',
  'Jua',
  'Gowun Batang',
  'Nanum Pen Script',
  'Gugi',
]

export const randomFont = () => FONTS[Math.floor(Math.random() * FONTS.length)]
