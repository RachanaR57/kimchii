-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- Lets a signed-in user delete their own account from inside the app.
-- Run this once in the Supabase dashboard: SQL Editor -> New query -> paste -> Run.
-- It is safe to run again; a second run changes nothing.
--
-- It does three things:
--   1. Adds a column that records which account added each memory. Until now a memory
--      only carried the nickname, and two people in a group can share a nickname.
--   2. Fills that column in for existing memories wherever the nickname points to
--      exactly one member of the group.
--   3. Adds delete_account(), which the app calls from Profile -> Delete my account.
--
-- What deleting an account does:
--   * A group where the user is the only member is deleted, with its memories.
--   * In a group shared with others, the user is taken out, the longest-standing
--     member becomes the owner if needed, and the memories the user added stay
--     but lose the user's name.
--   * The sign-in itself (email and password) is deleted.

begin;

-- 1. Which account added each memory ------------------------------------------------

alter table public.entries
  add column if not exists created_by_user uuid;
create index if not exists entries_created_by_user_idx on public.entries (created_by_user);

-- This replaces the function from the groups setup. The time stamp and the "ignore older
-- edits" rule are unchanged; the lines about created_by_user are new.
create or replace function public.kimchii_stamp_entry()
returns trigger language plpgsql set search_path = '' as $$
begin
  if tg_op = 'INSERT' then
    -- The server fills this in from the sign-in, so a phone cannot claim to be someone else.
    new.created_by_user := auth.uid();
  else
    if new.updated_at < old.updated_at then
      return null;
    end if;
    -- A phone may not hand a memory to a different account. Clearing it is allowed
    -- (that is what deleting an account does), and so is the one-off fill-in below,
    -- which runs from the SQL editor where nobody is signed in.
    if new.created_by_user is not null
       and new.created_by_user is distinct from old.created_by_user
       and auth.uid() is not null then
      new.created_by_user := old.created_by_user;
    end if;
  end if;
  new.synced_at := (extract(epoch from clock_timestamp()) * 1000)::bigint;
  return new;
end $$;

-- 2. Existing memories: use the nickname, but only where it is not ambiguous -------------

update public.entries e
set created_by_user = (
  select m.user_id::text::uuid from public.space_members m
  where m.space_id::text = e.space_id::text and m.display_name = e.created_by)
where e.created_by_user is null
  and (select count(*) from public.space_members m
       where m.space_id::text = e.space_id::text and m.display_name = e.created_by) = 1;

-- 3. Deleting an account ---------------------------------------------------------------

create or replace function public.delete_account()
returns void language plpgsql security definer set search_path = '' as $$
declare
  v_user text := auth.uid()::text;
  v_now bigint := (extract(epoch from clock_timestamp()) * 1000)::bigint;
  v_mine record;
begin
  if v_user is null then raise exception 'Sign in first'; end if;

  for v_mine in
    select m.space_id::text as group_id,
           m.display_name,
           (select count(*) from public.space_members o where o.space_id = m.space_id) as people
    from public.space_members m
    where m.user_id::text = v_user
  loop
    if v_mine.people <= 1 then
      -- Nobody else is here, so the group and what is in it go too.
      delete from public.entries where space_id::text = v_mine.group_id;
      delete from public.space_members where space_id::text = v_mine.group_id;
      delete from public.spaces where id::text = v_mine.group_id;
    else
      -- The memories stay with the group, without the name or the account.
      -- updated_at moves forward so that the other members' phones pick up the change.
      update public.entries e
      set created_by = '', created_by_user = null, updated_at = greatest(e.updated_at + 1, v_now)
      where e.space_id::text = v_mine.group_id
        and (
          -- The normal case: the memory is recorded as this account's.
          e.created_by_user::text = v_user
          -- Older memories that step 2 could not fill in: go by the nickname, and leave
          -- them alone if another member uses the same one.
          or (e.created_by_user is null
              and e.created_by = v_mine.display_name
              and not exists (
                select 1 from public.space_members o
                where o.space_id::text = v_mine.group_id
                  and o.user_id::text <> v_user
                  and o.display_name = v_mine.display_name)));

      delete from public.space_members
      where space_id::text = v_mine.group_id and user_id::text = v_user;

      -- If that was the owner, whoever has been there longest takes over (same as leave_group).
      update public.space_members m set role = 'owner'
      where m.space_id::text = v_mine.group_id
        and not exists (
          select 1 from public.space_members o where o.space_id = m.space_id and o.role = 'owner')
        and m.user_id = (
          select n.user_id from public.space_members n where n.space_id = m.space_id
          order by n.joined_at, n.user_id limit 1);
    end if;
  end loop;

  -- Last: the sign-in itself. Supabase removes its sessions along with it.
  delete from auth.users where id::text = v_user;
end $$;

-- Only a signed-in user may call it, and it only ever acts on the caller.
revoke execute on function public.delete_account() from public, anon;
grant execute on function public.delete_account() to authenticated;

commit;

notify pgrst, 'reload schema';

-- A quick look at the result: how many memories now have an account recorded.
select count(*) as memories,
       count(created_by_user) as with_account,
       count(*) - count(created_by_user) as without_account
from public.entries;
