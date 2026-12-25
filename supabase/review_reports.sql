-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- For you, the person running Kimchii: shows the memories people have reported.
-- Paste it into the Supabase SQL Editor and press Run. This query only reads.
--
-- Both app stores expect reports to be looked at promptly, so check this regularly
-- once the app is public.

select e.id as memory_id,
       s.name as group_name,
       e.created_by as added_by,
       concat_ws(' · ', e.type, e.restaurant_name, e.title, e.city, e.country, e.date) as memory,
       e.notes,
       e.dishes,
       e.is_deleted as already_removed,
       count(*) as times_reported,
       min(r.created_at) as first_reported,
       string_agg(u.email, ', ') as reported_by
from public.memory_reports r
left join public.entries e on e.id::text = r.entry_id
left join public.spaces s on s.id::text = r.group_id
left join auth.users u on u.id = r.reported_by
group by e.id, s.name, e.created_by, e.type, e.restaurant_name, e.title, e.city, e.country,
         e.date, e.notes, e.dishes, e.is_deleted
order by first_reported desc;

-- What to do about a report. Copy one of these into a new query, put the memory_id from
-- the table above in place of MEMORY-ID, and run it.
--
-- Remove the memory for everyone in its group (same as the owner removing it in the app):
--
--   update public.entries
--   set is_deleted = true, updated_at = updated_at + 1
--   where id::text = 'MEMORY-ID';
--
-- Decide it is fine and close the report. The memory becomes visible again to the people
-- who reported it, the next time their app syncs:
--
--   delete from public.memory_reports where entry_id = 'MEMORY-ID';
