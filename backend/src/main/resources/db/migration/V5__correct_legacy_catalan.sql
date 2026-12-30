-- The dictionary attests both legacy expressions as Catalan, not Spanish:
-- https://www.diccionari.cat/GDLC/oli ("haver begut oli")
-- https://www.diccionari.cat/GDLC/cadira ("n'hi ha per a llogar-hi cadires")
INSERT INTO language_types (id, language) VALUES (26, 'Catalan');

-- Change only the known legacy rows if their original text and assignment still
-- match the dump. Preserve contributor edits, IDs, metadata, and all connections.
UPDATE sayings SET language_type = 26
WHERE language_type = 6
  AND ((id = 7 AND original_text = 'Ja has begut oli')
    OR (id = 8 AND original_text = 'N''hi ha per llogar cadires'));
