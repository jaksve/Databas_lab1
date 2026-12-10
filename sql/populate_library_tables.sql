SET search_path TO library;

INSERT INTO T_Book(title,publish_date,isbn) VALUES ('psykologi för hundar',NOW(),'978-0-306-40615-7');
INSERT INTO T_Book(title,publish_date,isbn) VALUES ('Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!',NOW(),'928-0-306-40615-7');
INSERT INTO T_Book(title,publish_date,isbn) VALUES ('29 ganska tråkiga mackor',NOW(),'938-0-306-40615-7');
INSERT INTO T_Book(title,publish_date,isbn) VALUES ('The Hunger Games 29: Lunchdags',NOW(),'958-0-306-40615-7');

INSERT INTO T_Author(name,dob) VALUES ('Geordie Greep',DATE '1970-02-03');
INSERT INTO T_Author(name,dob) VALUES ('Karl Ove Knausgård',DATE '1969-12-06');
INSERT INTO T_Author(name,dob) VALUES ('Sigmund Helge',DATE '1970-02-03');
INSERT INTO T_Author(name,dob) VALUES ('Lisa Godzilla Hårddisksson',DATE '1970-02-03');

INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = 'psykologi för hundar'
  AND a.name = 'Lisa Godzilla Hårddisksson';


INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND a.name = 'Sigmund Helge';


INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = '29 ganska tråkiga mackor'
  AND a.name = 'Geordie Greep';


INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM T_Book b, T_Author a
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND a.name = 'Karl Ove Knausgård';




-- Test users. The password is the username + 123, for example hooba / hooba123.
-- We only store a hash of the password, made by public.crypt().
INSERT INTO T_User(name,dob,username,password_hash) VALUES ('Hooba Stankgård',DATE '1970-02-03','hooba',public.crypt('hooba123',public.gen_salt('bf')));
INSERT INTO T_User(name,dob,username,password_hash) VALUES ('Eminem Rappareson',DATE '1970-02-03','eminem',public.crypt('eminem123',public.gen_salt('bf')));
INSERT INTO T_User(name,dob,username,password_hash) VALUES ('Kjell Attack',DATE '1970-02-03','kjell',public.crypt('kjell123',public.gen_salt('bf')));
INSERT INTO T_User(name,dob,username,password_hash) VALUES ('Guest',DATE '2000-01-01','guest',public.crypt('guest123',public.gen_salt('bf')));


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,4 
FROM T_Book b, T_User u
WHERE b.title = '29 ganska tråkiga mackor'
  AND u.name = 'Eminem Rappareson';


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,5 
FROM T_Book b, T_User u
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND u.name = 'Hooba Stankgård';


INSERT INTO T_User_Rating(uno, bno,rating)
SELECT u.uno, b.bno,2 
FROM T_Book b, T_User u
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND u.name = 'Eminem Rappareson';




INSERT INTO T_Genre(genre_name) VALUES ('Psychological horror');
INSERT INTO T_Genre(genre_name) VALUES ('Romance-Thriller-Slice-Of-Life-Horror-Core');
INSERT INTO T_Genre(genre_name) VALUES ('Dungeon Novel');
INSERT INTO T_Genre(genre_name) VALUES ('Poetry');
INSERT INTO T_Genre(genre_name) VALUES ('Wordless Poetry');
INSERT INTO T_Genre(genre_name) VALUES ('Cooking');



INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND g.genre_name = 'Cooking';


INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'Fem idol-deltagare som kan ha mördat palme. Nummer fyra kommer överraska dig!'
  AND g.genre_name = 'Psychological horror';


INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'psykologi för hundar'
  AND g.genre_name = 'Wordless Poetry';

INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = '29 ganska tråkiga mackor'
  AND g.genre_name = 'Dungeon Novel';

INSERT INTO T_Book_Genre(bno, gno)
SELECT b.bno, g.gno
FROM T_Book b, T_Genre g
WHERE b.title = 'The Hunger Games 29: Lunchdags'
  AND g.genre_name = 'Romance-Thriller-Slice-Of-Life-Horror-Core';

SET search_path TO library;

INSERT INTO T_Book(title, publish_date, isbn) VALUES
                                                  ('The Hunger Games 30: Fikapaus', NOW(), '978-0-000-10001-6'),
                                                  ('Harry Potter och den försvunna matlådan', NOW(), '978-0-000-10002-3'),
                                                  ('101 sätt att undvika ögonkontakt med sin granne', NOW(), '978-0-000-10003-0'),
                                                  ('Hur man förlorar en diskussion med en mikrovågsugn', NOW(), '978-0-000-10004-7'),
                                                  ('Kanelbullens mörka förflutna', NOW(), '978-0-000-10005-4'),
                                                  ('Svensk kollektivtrafik: sorgens fem faser', NOW(), '978-0-000-10006-1'),
                                                  ('Fem skäl till att din katt inte respekterar dig. Nummer tre är personlig!', NOW(), '978-0-000-10007-8'),
                                                  ('Den gamle mannen och parkeringsboten', NOW(), '978-0-000-10008-5'),
                                                  ('Jag gick till IKEA för en lampa och kom hem med ett nytt liv', NOW(), '978-0-000-10009-2'),
                                                  ('Hur man överlever ett grupparbete utan att bli efterlyst', NOW(), '978-0-000-10011-5'),
                                                  ('Poesi för människor som inte orkar läsa', NOW(), '978-0-000-10012-2'),
                                                  ('Mitt liv som en oöppnad burk tonfisk', NOW(), '978-0-000-10013-9'),
                                                  ('30 ännu tråkigare mackor: den efterlängtade uppföljaren', NOW(), '978-0-000-10014-6'),
                                                  ('PostgreSQL och andra orsaker till sömnbrist', NOW(), '978-0-000-10015-3');

INSERT INTO T_Author(name, dob) VALUES
                                    ('Bengt von Databas', DATE '1965-04-12'),
                                    ('Astrid Linuxgren', DATE '1978-09-21'),
                                    ('Karl Marx Johansson', DATE '1982-03-14'),
                                    ('Greta Transaktionsson', DATE '1991-11-08'),
                                    ('Hans Olof Ångestlund', DATE '1972-06-30'),
                                    ('Erik Eriksson Eriksson', DATE '1985-01-01'),
                                    ('Göran NULL Persson', DATE '1969-07-15'),
                                    ('Anders Andersson Andersson', DATE '1976-12-24');

INSERT INTO T_Genre(genre_name) VALUES
                                    ('Existential crisis'),
                                    ('Scandinavian social anxiety'),
                                    ('Unnecessary autobiography'),
                                    ('Public transport horror'),
                                    ('Academic trauma'),
                                    ('Kitchen philosophy'),
                                    ('Database-related suffering'),
                                    ('Psychological cooking');

-- ---------------------------------------------------------------------
-- Links for the books, authors and genres above.
-- We match on title and name instead of writing the ids by hand,
-- so this still works if the ids are different in another database.
--
-- 'Mitt liv som en oöppnad burk tonfisk' gets NO author, genre or rating
-- on purpose. It is used to test that LEFT JOIN still returns a book
-- with empty lists (the can is unopened, so there is nothing inside).
-- ---------------------------------------------------------------------

SET search_path TO library;

INSERT INTO T_Book_Author (bno, ano)
SELECT b.bno, a.ano
FROM (VALUES
    ('The Hunger Games 30: Fikapaus',                      'Sigmund Helge'),
    ('Harry Potter och den försvunna matlådan',            'Lisa Godzilla Hårddisksson'),
    ('Harry Potter och den försvunna matlådan',            'Anders Andersson Andersson'),
    ('101 sätt att undvika ögonkontakt med sin granne',    'Hans Olof Ångestlund'),
    ('Hur man förlorar en diskussion med en mikrovågsugn', 'Karl Marx Johansson'),
    ('Kanelbullens mörka förflutna',                       'Geordie Greep'),
    ('Svensk kollektivtrafik: sorgens fem faser',          'Astrid Linuxgren'),
    ('Svensk kollektivtrafik: sorgens fem faser',          'Hans Olof Ångestlund'),
    ('Fem skäl till att din katt inte respekterar dig. Nummer tre är personlig!', 'Karl Ove Knausgård'),
    ('Den gamle mannen och parkeringsboten',               'Göran NULL Persson'),
    ('Jag gick till IKEA för en lampa och kom hem med ett nytt liv', 'Karl Ove Knausgård'),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Greta Transaktionsson'),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Bengt von Databas'),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Astrid Linuxgren'),
    ('Poesi för människor som inte orkar läsa',            'Lisa Godzilla Hårddisksson'),
    ('30 ännu tråkigare mackor: den efterlängtade uppföljaren', 'Geordie Greep'),
    ('PostgreSQL och andra orsaker till sömnbrist',        'Bengt von Databas'),
    ('PostgreSQL och andra orsaker till sömnbrist',        'Greta Transaktionsson')
) AS link(title, author_name)
JOIN T_Book b   ON b.title = link.title
JOIN T_Author a ON a.name = link.author_name;

INSERT INTO T_Book_Genre (bno, gno)
SELECT b.bno, g.gno
FROM (VALUES
    ('The Hunger Games 30: Fikapaus',                      'Cooking'),
    ('The Hunger Games 30: Fikapaus',                      'Kitchen philosophy'),
    ('Harry Potter och den försvunna matlådan',            'Psychological horror'),
    ('Harry Potter och den försvunna matlådan',            'Cooking'),
    ('101 sätt att undvika ögonkontakt med sin granne',    'Scandinavian social anxiety'),
    ('Hur man förlorar en diskussion med en mikrovågsugn', 'Kitchen philosophy'),
    ('Hur man förlorar en diskussion med en mikrovågsugn', 'Existential crisis'),
    ('Kanelbullens mörka förflutna',                       'Psychological cooking'),
    ('Kanelbullens mörka förflutna',                       'Unnecessary autobiography'),
    ('Svensk kollektivtrafik: sorgens fem faser',          'Public transport horror'),
    ('Svensk kollektivtrafik: sorgens fem faser',          'Existential crisis'),
    ('Fem skäl till att din katt inte respekterar dig. Nummer tre är personlig!', 'Scandinavian social anxiety'),
    ('Den gamle mannen och parkeringsboten',               'Existential crisis'),
    ('Jag gick till IKEA för en lampa och kom hem med ett nytt liv', 'Unnecessary autobiography'),
    ('Jag gick till IKEA för en lampa och kom hem med ett nytt liv', 'Existential crisis'),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Academic trauma'),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Scandinavian social anxiety'),
    ('Poesi för människor som inte orkar läsa',            'Poetry'),
    ('Poesi för människor som inte orkar läsa',            'Wordless Poetry'),
    ('30 ännu tråkigare mackor: den efterlängtade uppföljaren', 'Dungeon Novel'),
    ('30 ännu tråkigare mackor: den efterlängtade uppföljaren', 'Cooking'),
    ('PostgreSQL och andra orsaker till sömnbrist',        'Database-related suffering'),
    ('PostgreSQL och andra orsaker till sömnbrist',        'Academic trauma')
) AS link(title, genre_name)
JOIN T_Book b  ON b.title = link.title
JOIN T_Genre g ON g.genre_name = link.genre_name;

-- Ratings 1-5. Some books get ratings from several users, some get none.
INSERT INTO T_User_Rating (bno, uno, rating)
SELECT b.bno, u.uno, r.rating
FROM (VALUES
    ('PostgreSQL och andra orsaker till sömnbrist',        'Hooba Stankgård',   5),
    ('PostgreSQL och andra orsaker till sömnbrist',        'Kjell Attack',      4),
    ('PostgreSQL och andra orsaker till sömnbrist',        'Eminem Rappareson', 5),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Kjell Attack', 3),
    ('Hur man överlever ett grupparbete utan att bli efterlyst', 'Hooba Stankgård', 2),
    ('29 ganska tråkiga mackor',                           'Kjell Attack',      1),
    ('30 ännu tråkigare mackor: den efterlängtade uppföljaren', 'Eminem Rappareson', 1),
    ('Jag gick till IKEA för en lampa och kom hem med ett nytt liv', 'Hooba Stankgård', 4),
    ('Kanelbullens mörka förflutna',                       'Kjell Attack',      5),
    ('Svensk kollektivtrafik: sorgens fem faser',          'Eminem Rappareson', 3)
) AS r(title, user_name, rating)
JOIN T_Book b ON b.title = r.title
JOIN T_User u ON u.name = r.user_name;
