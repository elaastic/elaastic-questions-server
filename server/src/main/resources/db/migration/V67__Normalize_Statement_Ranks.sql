UPDATE statement AS target
JOIN (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY subject_id ORDER BY `rank`, id) - 1 AS position
    FROM statement
    WHERE subject_id IS NOT NULL
) AS ranked ON ranked.id = target.id
SET target.`rank` = ranked.position;
