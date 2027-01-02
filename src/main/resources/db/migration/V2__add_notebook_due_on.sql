alter table notebook add column due_on date;
-- 꺼낼 날 없이 만든 노트 — 새 노트의 기본값과 같은 3일 뒤
update notebook set due_on = dateadd(day, 3, touched_on);
alter table notebook alter column due_on set not null;
