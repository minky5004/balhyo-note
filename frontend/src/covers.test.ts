import { expect, test } from 'vitest'
import { coverLook } from './covers.ts'

test.each([
  ['#ffffff', '#000'],
  ['#f0e68c', '#000'],
  ['#1a2b4c', '#fff'],
  ['#000000', '#fff'],
])('직접 고른 색 %s 위의 글씨는 %s', (color, text) => {
  expect(coverLook(color).style).toMatchObject({ '--t': text })
})

test('준비된 색은 정해 둔 글씨 색과 무늬를 쓴다', () => {
  expect(coverLook('PINK')).toEqual({ 'data-color': 'PINK', style: undefined })
})
