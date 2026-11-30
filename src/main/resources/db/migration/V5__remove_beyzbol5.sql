-- V5: owner decision (2026-11-30): no Beyzbol5. Removes the Beyzbol sub-branches added in V4
-- (Beyzbol5, and the lone "Beyzbol" sub-branch that only repeated the branch name). Their aliases
-- ("beyzbol 5", "baseball5") go with them through on delete cascade. V4 is applied, so it isn't edited.
-- Spec: docs/research/branch-list.md.

delete from sub_branch
where branch_id = (select id from branch where slug = 'beyzbol')
  and slug in ('beyzbol5', 'beyzbol');
