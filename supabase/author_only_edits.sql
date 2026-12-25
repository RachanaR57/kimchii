-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- Makes a memory changeable only by the person who added it.
--
-- Until now, anyone in a group could edit or delete any memory in it. After this, the server
-- refuses a change to a memory unless it comes from the account that added it. Everyone in
-- the group can still read every memory and add their own.
--
-- Paste all of it into the Supabase SQL Editor and press Run. It runs as one transaction,
-- so if any line fails, nothing changes. It is safe to run again.
--
-- Good to know:
--   * Deleting a memory in the app is an edit (the memory is marked as deleted), so this
--     one rule covers deleting too.
--   * The app's own functions (deleting an account, for example) are not held back by this
--     rule, and neither is anything you run here in the SQL Editor.
--   * A memory with no account recorded belongs to nobody, so nobody can change it in the
--     app. That is the case for memories whose author deleted their account. The table at
--     the end shows whether any others are left without one.

begin;

-- 1. Older memories that still have no account: try the nickname once more, where it
--    points to exactly one member of the group. (delete_account.sql did the same.)
update public.entries e
set created_by_user = (
  select m.user_id::text::uuid from public.space_members m
  where m.space_id::text = e.space_id::text and m.display_name = e.created_by)
where e.created_by_user is null
  and e.created_by <> ''
  and (select count(*) from public.space_members m
       where m.space_id::text = e.space_id::text and m.display_name = e.created_by) = 1;

-- 2. The rule itself. "using" is checked against the memory as it is stored, "with check"
--    against the memory as it would be after the change. Both must be true.
drop policy if exists "groups: members can edit memories" on public.entries;
drop policy if exists "groups: authors can edit their memories" on public.entries;
create policy "groups: authors can edit their memories" on public.entries
  for update to authenticated
  using (
    space_id::text in (select public.kimchii_my_groups())
    and created_by_user = (select auth.uid()))
  with check (
    space_id::text in (select public.kimchii_my_groups())
    and created_by_user = (select auth.uid()));

commit;

notify pgrst, 'reload schema';

-- A look at the result: memories that nobody can change, by group and name.
-- No rows means every memory has an author.
select s.name as group_name,
       case when e.created_by = '' then '(account deleted)' else e.created_by end as added_by,
       count(*) as memories_nobody_can_change
from public.entries e
join public.spaces s on s.id::text = e.space_id::text
where e.created_by_user is null and not e.is_deleted
group by 1, 2
order by 1, 2;
