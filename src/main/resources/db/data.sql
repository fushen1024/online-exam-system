-- Built-in question types only. No demo accounts, recordings or provider settings.
USE exam_system_demo;
INSERT INTO question_type (name, answer_form, teacher_id, sort_order, enabled) VALUES
  ('单选题', 'SINGLE', NULL, 1, 1),
  ('多选题', 'MULTI', NULL, 2, 1),
  ('判断题', 'JUDGE', NULL, 3, 1),
  ('主观题', 'TEXT', NULL, 4, 1);
