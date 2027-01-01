export default function App() {
  return (
    <main>
      <div className="guide">
        <h1>첫 노트를 만들어 보세요</h1>
        <p>주제를 적고 다시 볼 날을 정하면, 그날 책장에서 꺼내 드립니다.</p>
        <button type="button">새 노트</button>
      </div>
      <section className="shelf" aria-label="책장">
        <div className="cover" aria-hidden="true">
          <b>무엇을 적어 둘까요?</b>
          <small>메모 0장</small>
        </div>
      </section>
    </main>
  )
}
