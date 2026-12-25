-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- Removes access rules and permissions left over from before groups were added.
-- No memories, groups or accounts are touched: only who is allowed to do what.
--
-- Paste all of it into the Supabase SQL Editor and press Run. It runs as one transaction,
-- so if any line fails, nothing changes. Afterwards run check_access_rules.sql again.
--
-- Why each part is here:
--
--  1. The older rules. The "groups: ..." rules replaced them. Two of them are dangerous
--     to leave lying around: "join spaces" lets anyone add themselves to any group without
--     an invite code, and "create spaces" lets anyone create a group directly. Today both
--     are blocked only because the permission to insert into those tables was taken away.
--     If that permission ever came back, the hole would open. Dropping the rules closes it
--     for good.
--  2. my_space_ids() was only used by those older rules.
--  3. Someone who is not signed in never needs to touch these tables.
--  4. Someone who is signed in only needs to read, add and edit memories, and to read
--     groups and members. Everything else goes through the app's functions.

begin;

-- 1. Older rules, replaced by the "groups: ..." ones
drop policy if exists "insert my space entries" on public.entries;
drop policy if exists "read my space entries" on public.entries;
drop policy if exists "update my space entries" on public.entries;
drop policy if exists "join spaces" on public.space_members;
drop policy if exists "see own memberships" on public.space_members;
drop policy if exists "create spaces" on public.spaces;
drop policy if exists "see my spaces" on public.spaces;

-- 2. The helper those rules used. If anything else still depends on it, this line fails
--    and the whole script is undone, which is the safe outcome.
drop function if exists public.my_space_ids();

-- 3. Not signed in: no access to the tables at all
revoke all on public.entries, public.spaces, public.space_members from anon;

-- 4. Signed in: only what the app uses
revoke delete, truncate, references, trigger on public.entries from authenticated;
revoke truncate, references, trigger on public.spaces, public.space_members from authenticated;

commit;

notify pgrst, 'reload schema';
