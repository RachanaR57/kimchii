-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- Adds two things people can do with a memory that someone else added:
--
--   * The group's owner can remove it from the group (remove_memory).
--   * Any member can report it (report_memory). The report is stored in the table
--     memory_reports for you to look at; see review_reports.sql. The app hides a reported
--     memory from the person who reported it. Nobody else in the group is told.
--
-- Run this BEFORE opening a build of the app that has these features: that build reads
-- memory_reports at the end of every sync, and shows a sync error until the table exists.
--
-- Paste all of it into the Supabase SQL Editor and press Run. It runs as one transaction,
-- so if any line fails, nothing changes. It is safe to run again.

begin;

-- 1. Where reports are kept -------------------------------------------------------------

create table if not exists public.memory_reports (
  id bigint generated always as identity primary key,
  entry_id text not null,
  group_id text not null,
  -- When an account is deleted, its reports go with it.
  reported_by uuid not null references auth.users (id) on delete cascade,
  created_at timestamptz not null default now(),
  -- One report per person per memory, however often they tap Report.
  unique (entry_id, reported_by)
);

alter table public.memory_reports enable row level security;

-- People can read their own reports (that is how the app knows what to hide after signing
-- in on another phone) and nothing else. Reports are only ever added by report_memory().
revoke all on public.memory_reports from public, anon, authenticated;
grant select on public.memory_reports to authenticated;

drop policy if exists "reports: people can see their own" on public.memory_reports;
create policy "reports: people can see their own" on public.memory_reports
  for select to authenticated
  using (reported_by = (select auth.uid()));

-- 2. Reporting a memory -----------------------------------------------------------------

create or replace function public.report_memory(p_entry_id text)
returns void language plpgsql security definer set search_path = '' as $$
declare
  v_user uuid := auth.uid();
  v_group text;
  v_author uuid;
begin
  if v_user is null then raise exception 'Sign in first'; end if;

  select e.space_id::text, e.created_by_user into v_group, v_author
  from public.entries e where e.id::text = p_entry_id;

  -- The same answer whether the memory does not exist or is in a group the caller is not
  -- in, so that nobody can find out which memories exist.
  if v_group is null or v_group not in (select public.kimchii_my_groups()) then
    raise exception 'Memory not found';
  end if;
  if v_author = v_user then raise exception 'You added this memory yourself'; end if;

  insert into public.memory_reports (entry_id, group_id, reported_by)
  values (p_entry_id, v_group, v_user)
  on conflict (entry_id, reported_by) do nothing;
end $$;

-- 3. The owner removing a memory from the group ----------------------------------------------

create or replace function public.remove_memory(p_entry_id text)
returns void language plpgsql security definer set search_path = '' as $$
declare
  v_user uuid := auth.uid();
  v_now bigint := (extract(epoch from clock_timestamp()) * 1000)::bigint;
  v_group text;
  v_author uuid;
begin
  if v_user is null then raise exception 'Sign in first'; end if;

  select e.space_id::text, e.created_by_user into v_group, v_author
  from public.entries e where e.id::text = p_entry_id;

  if v_group is null or v_group not in (select public.kimchii_my_groups()) then
    raise exception 'Memory not found';
  end if;

  if v_author is distinct from v_user and not exists (
    select 1 from public.space_members m
    where m.space_id::text = v_group and m.user_id::text = v_user::text and m.role = 'owner'
  ) then
    raise exception 'Only the group''s owner can remove this memory';
  end if;

  -- The same thing deleting does in the app: the memory is marked as deleted, and
  -- updated_at moves forward so that every member's phone picks the change up.
  update public.entries e
  set is_deleted = true, updated_at = greatest(e.updated_at + 1, v_now)
  where e.id::text = p_entry_id;
end $$;

-- Only a signed-in user may call them.
revoke execute on function public.report_memory(text), public.remove_memory(text) from public, anon;
grant execute on function public.report_memory(text), public.remove_memory(text) to authenticated;

commit;

notify pgrst, 'reload schema';
