/** 날짜는 모두 서버와 같은 `2027-01-02` 모양 — 글자 순서가 곧 날짜 순서 */

const format = (date: string, options: Intl.DateTimeFormatOptions) =>
  new Date(date).toLocaleDateString('ko-KR', { ...options, timeZone: 'UTC' })

/** 1월 2일 토요일 */
export const longDate = (date: string) => format(date, { month: 'long', day: 'numeric', weekday: 'long' })

/** 1월 2일 */
export const dayDate = (date: string) => format(date, { month: 'long', day: 'numeric' })

/** 1.2 */
export const shortDate = (date: string) => date.split('-').slice(1).map(Number).join('.')

export function addDays(date: string, days: number) {
  const moved = new Date(date)
  moved.setUTCDate(moved.getUTCDate() + days)
  return moved.toISOString().slice(0, 10)
}
