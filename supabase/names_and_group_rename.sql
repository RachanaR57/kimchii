-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- Lets people change their nickname and lets a group's owner rename the group.
--
--   * change_my_name: the new name is used for the caller in every group they are in, and
--     on every memory they added.
--   * rename_group: only the group's owner may.
--   * The name on a memory can from now on only be changed by the server's own functions,
--     never by a phone. Otherwise a phone that was offline during a name change could put
--     the old name back the next time it uploads an edit.
--
-- Run this BEFORE using a build of the app that has these features. Until then, "Change
-- nickname" and "Rename group" in that build fail with an error and change nothing.
--
-- Paste all of it into the Supabase SQL Editor and press Run. It runs as one transaction,
-- so if any line fails, nothing changes. It is safe to run again.

begin;

-- 1. The function that runs on every save of a memory ---------------------------------------
--
-- This replaces the version from delete_account.sql. Everything is unchanged except the
-- block marked NEW.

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
    -- (that is what deleting an account does), and so is the one-off fill-in,
    -- which runs from the SQL editor where nobody is signed in.
    if new.created_by_user is not null
       and new.created_by_user is distinct from old.created_by_user
       and auth.uid() is not null then
      new.created_by_user := old.created_by_user;
    end if;
    -- NEW: a save that comes from a phone keeps the name already on the memory. The app's
    -- own functions (change_my_name, delete_account) run as the database owner, not as
    -- "authenticated", so they can still change it.
    if current_user in ('authenticated', 'anon') then
      new.created_by := old.created_by;
    end if;
  end if;
  new.synced_at := (extract(epoch from clock_timestamp()) * 1000)::bigint;
  return new;
end $$;

-- 2. Changing your name everywhere --------------------------------------------------------------

create or replace function public.change_my_name(p_name text)
returns void language plpgsql security definer set search_path = '' as $$
declare
  v_user text := auth.uid()::text;
  v_name text;
begin
  if v_user is null then raise exception 'Sign in first'; end if;
  v_name := public.kimchii_clean_name(p_name, 'your name');

  update public.space_members m
  set display_name = v_name
  where m.user_id::text = v_user and m.display_name is distinct from v_name;

  -- updated_at moves forward by the smallest step, so that other phones pick the new name
  -- up, while an edit someone made offline in the meantime still counts as the newer one.
  update public.entries e
  set created_by = v_name, updated_at = e.updated_at + 1
  where e.created_by_user::text = v_user and e.created_by is distinct from v_name;
end $$;

-- 3. Renaming a group ----------------------------------------------------------------------------

create or replace function public.rename_group(p_group_id text, p_name text)
returns void language plpgsql security definer set search_path = '' as $$
declare
  v_user text := auth.uid()::text;
  v_name text;
begin
  if v_user is null then raise exception 'Sign in first'; end if;
  if not exists (
    select 1 from public.space_members m
    where m.space_id::text = p_group_id and m.user_id::text = v_user and m.role = 'owner'
  ) then
    raise exception 'Only the owner can rename the group';
  end if;
  v_name := public.kimchii_clean_name(p_name, 'a group name');

  update public.spaces s set name = v_name where s.id::text = p_group_id;
end $$;

-- Only a signed-in user may call them.
revoke execute on function public.change_my_name(text), public.rename_group(text, text) from public, anon;
grant execute on function public.change_my_name(text), public.rename_group(text, text) to authenticated;

commit;

notify pgrst, 'reload schema';
