-- V17: admin hold on a course (API step 9b, doc 23). An admin takedown (unpublish) sets the hold, and while it is set the
-- provider cannot publish the course again (409 COURSE_ON_ADMIN_HOLD). The admin releases it by hand.
-- admin_hold_note is shown to the provider's team (it explains the takedown) and never to the public: no personal data in it.
alter table course add column admin_hold_at timestamptz;
alter table course add column admin_hold_note varchar(500);
