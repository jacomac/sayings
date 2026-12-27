-- Converted from erstelldaten/db_dump.sql: IDs and contributor data retained,
-- HTML entities decoded to Unicode, MySQL escaping converted to SQL escaping.
INSERT INTO language_types (id, language) VALUES
    (0, 'Other'), (1, 'English'), (2, 'German'), (3, 'French'),
    (4, 'Italian'), (5, 'Greek'), (6, 'Spanish'), (7, 'Irish'),
    (8, 'Portuguese'), (9, 'Danish'), (10, 'Swedish'),
    (11, 'Norwegian'), (12, 'Finnish'), (13, 'Dutch');

INSERT INTO sayings (id, original_text, translated_text, language_type, comment, mail_editor) VALUES
    (1, 'Wer anderen eine Grube gräbt, fällt selbst hinein.', 'Someone who digs a hole for somebody else, will fall in it himself.', 2, '', ''),
    (10, 'a bird in the hand is worth two in the bush', 'a bird in the hand is worth two in the bush', 1, 'a bird in the hand is worth two in the bush, obviously:-)', 'd.f.mac.randal@rl.ac.uk'),
    (3, 'Den Wald vor lauter Bäumen nicht sehen.', 'Not to see the forrest, because of all the trees in front of one''s sight.', 2, '', 'wulf@hlrs.de'),
    (7, 'Ja has begut oli', 'You have already drunken oil', 6, 'It means that you will lose/suffer', 'josep.valles@barcelona.sema.slb.com'),
    (8, 'N''hi ha per llogar cadires', 'There is to hire chairs', 6, 'It means that the situation is strange, so that you could hire chairs to people for them to look at it', 'josep.valles@barcelona.sema.slb.com'),
    (9, 'Cantamanyanas', 'Morningsinger', 6, 'Somebody who spoils the party', 'josep.valles@barcelona.sema.slb.com'),
    (15, 'Lügen haben kurze Beine.', 'Lies have short legs.', 2, 'That means that if someone lies, it usually doesn''t last long until people find out.', 'wulf@hlrs.de'),
    (16, 'Morgenstund hat Gold im Mund.', 'the morning hours have gold in their mouth.', 2, 'This basically means that early morning is a good time of day to be up and do something.', 'wulf@hlrs.de'),
    (17, 'Einen Charme wie eine Mülltonne haben', 'To be as polite and charming as a waste bin.', 2, 'When somebody has no class or style in the way he behaves.', 'wulf@hlrs.de');

SELECT setval(pg_get_serial_sequence('sayings', 'id'), (SELECT max(id) FROM sayings));
