-- Copyright (c) 2026 Rachana R. All rights reserved.
--
-- This file is part of Kimchii.
--
-- Shows who is allowed to do what in the database. It only reads; nothing is changed.
--
-- Paste all of it into the Supabase SQL Editor and press Run. The result has four parts:
--
--   1 table             every table the app can reach, and whether row security is on.
--                       Each one must say ON. A table that says OFF can be read and changed
--                       by anyone who has the app, signed in or not.
--   2 rule              each row-security rule: who it applies to and what it lets through.
--                       Rules add up, so one loose rule left over from earlier (for example
--                       "using: true") opens the table whatever the other rules say.
--   3 table permission  what the two app roles may attempt on each table at all.
--                       "anon" is someone who is not signed in; "authenticated" is signed in.
--   4 function          each function the app can call: whether it runs with the owner's
--                       powers, whether its search_path is pinned, and who may call it.

select 1 as part,
       'table' as kind,
       c.relname::text as name,
       case when c.relrowsecurity then 'row security ON'
            else 'row security OFF  <-- open to everyone'
       end as detail
from pg_class c
join pg_namespace n on n.oid = c.relnamespace
where n.nspname = 'public' and c.relkind in ('r', 'p')

union all

select 2,
       'rule',
       p.tablename::text || ': ' || p.policyname::text,
       p.cmd::text
         || ' for ' || array_to_string(p.roles, ', ')
         || ' | using: ' || coalesce(p.qual, '-')
         || ' | check: ' || coalesce(p.with_check, '-')
from pg_policies p
where p.schemaname = 'public'

union all

select 3,
       'table permission',
       g.table_name::text || ' -> ' || g.grantee::text,
       string_agg(g.privilege_type::text, ', ' order by g.privilege_type::text)
from information_schema.role_table_grants g
where g.table_schema = 'public' and g.grantee in ('anon', 'authenticated')
group by g.table_name, g.grantee

union all

select 4,
       'function',
       f.oid::regprocedure::text,
       case when f.prosecdef then 'runs as owner' else 'runs as caller' end
         || ' | '
         || coalesce(
              (select string_agg(setting, ', ')
               from unnest(f.proconfig) as setting
               where setting like 'search_path=%'),
              'search_path NOT SET')
         || ' | not signed in may call: ' || has_function_privilege('anon', f.oid, 'execute')::text
         || ' | signed in may call: ' || has_function_privilege('authenticated', f.oid, 'execute')::text
from pg_proc f
join pg_namespace n on n.oid = f.pronamespace
where n.nspname = 'public'

order by 1, 3;
