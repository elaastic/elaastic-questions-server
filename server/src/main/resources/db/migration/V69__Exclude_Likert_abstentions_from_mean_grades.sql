-- Recompute stored means for responses whose existing mean could include a Likert abstention.
UPDATE choice_interaction_response response
JOIN (
    SELECT pg.response_id,
           AVG(CASE WHEN NOT pg.hidden_by_teacher AND NOT pg.removed_by_teacher
                         AND NOT (pg.type = 'LIKERT' AND pg.grade = -1)
                    THEN pg.grade END) AS mean_grade
    FROM peer_grading pg
    GROUP BY pg.response_id
    HAVING SUM(CASE WHEN pg.type = 'LIKERT' AND pg.grade = -1
                         AND NOT pg.hidden_by_teacher AND NOT pg.removed_by_teacher
                    THEN 1 ELSE 0 END) > 0
) grades ON grades.response_id = response.id
SET response.mean_grade = grades.mean_grade;
